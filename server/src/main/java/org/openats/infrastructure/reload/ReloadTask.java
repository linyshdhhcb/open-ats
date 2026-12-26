package org.openats.infrastructure.reload;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.openats.infrastructure.reload.model.ReloadItem;
import org.openats.infrastructure.reload.model.ReloadResult;
import org.openats.infrastructure.reload.model.ReloadTarget;

/**
 * reload 线程
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
public class ReloadTask implements Runnable {

    private AbstractReloadCommand abstractReloadCommand;

    private boolean isInit = false;

    public ReloadTask(AbstractReloadCommand abstractReloadCommand) {
        this.abstractReloadCommand = abstractReloadCommand;
    }

    @Override
    public void run() {
        try {
            this.doTask();
        } catch (Throwable e) {
            log.error("", e);
        }
    }

    /**
     * 检测Identifier变化，执行reload
     */
    private void doTask() {
        if (!isInit) {
            this.abstractReloadCommand.init();
            isInit = true;
            return;
        }

        List<ReloadItem> reloadItems = this.abstractReloadCommand.readReloadItem();
        ConcurrentHashMap<String, String> tagIdentifierMap = this.abstractReloadCommand.getTagIdentifierMap();
        for (ReloadItem reloadItem : reloadItems) {
            String tag = reloadItem.getTag();
            String tagIdentifier = reloadItem.getIdentification();
            String preTagChangeIdentifier = tagIdentifierMap.get(tag);
            // 数据不一致
            if (preTagChangeIdentifier == null || !preTagChangeIdentifier.equals(tagIdentifier)) {
                this.abstractReloadCommand.putIdentifierMap(tag, tagIdentifier);
                // 执行重新加载此项的动作
                ReloadResult reloadResult = this.doReload(reloadItem);
                this.abstractReloadCommand.handleReloadResult(reloadResult);
            }
        }
    }

    /**
     * 方法调用
     *
     * @param reloadItem
     * @return
     */
    private ReloadResult doReload(ReloadItem reloadItem) {
        ReloadResult result = new ReloadResult();
        ReloadTarget reloadTarget = this.abstractReloadCommand.reloadObject(reloadItem.getTag());
        try {
            if (reloadTarget == null) {
                result.setResult(false);
                result.setException("不能从系统中找到对应的tag：" + reloadItem.getTag());
                return result;
            }

            Method method = reloadTarget.getMethod();
            if (method == null) {
                result.setResult(false);
                result.setException("reload方法不存在");
                return result;
            }

            result.setTag(reloadItem.getTag());
            result.setArgs(reloadItem.getArgs());
            result.setIdentification(reloadItem.getIdentification());
            result.setResult(true);
            int paramCount = method.getParameterCount();
            if (paramCount > 1) {
                result.setResult(false);
                result.setException("reload方法" + method.getName() + "参数太多");
                return result;
            }

            if (paramCount == 0) {
                method.invoke(reloadTarget.getReloadObject());
            } else {
                method.invoke(reloadTarget.getReloadObject(), reloadItem.getArgs());
            }
        } catch (Throwable throwable) {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            throwable.printStackTrace(pw);

            result.setResult(false);
            result.setException(throwable.toString());
        }
        return result;
    }

}
