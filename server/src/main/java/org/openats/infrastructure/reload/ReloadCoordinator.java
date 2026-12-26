package org.openats.infrastructure.reload;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.openats.infrastructure.reload.annotation.ReloadListener;
import org.openats.infrastructure.reload.model.ReloadTarget;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Service;
import org.springframework.util.ReflectionUtils;

/**
 * ReloadCoordinator 管理器
 * <p>
 * 可以在此类中添加 检测任务 以及注册 处理程序
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class ReloadCoordinator implements BeanPostProcessor {

    private static final String THREAD_NAME_PREFIX = "openats-reload";
    private static final int THREAD_COUNT = 1;

    @Value("${reload.interval-seconds}")
    private Integer intervalSeconds;

    @Resource
    private AbstractReloadCommand reloadCommand;

    private final Map<String, ReloadTarget> reloadObjectMap = new ConcurrentHashMap<>();

    private ScheduledThreadPoolExecutor threadPoolExecutor;

    @PostConstruct
    public void init() {
        if (threadPoolExecutor != null) {
            return;
        }

        this.threadPoolExecutor = new ScheduledThreadPoolExecutor(THREAD_COUNT, r -> {
            Thread t = new Thread(r, THREAD_NAME_PREFIX);
            if (!t.isDaemon()) {
                t.setDaemon(true);
            }
            return t;
        });
        this.threadPoolExecutor.scheduleWithFixedDelay(new ReloadTask(this.reloadCommand), 10, this.intervalSeconds, TimeUnit.SECONDS);
        this.reloadCommand.setReloadCoordinator(this);
    }

    @PreDestroy
    public void shutdown() {
        if (this.threadPoolExecutor != null) {
            this.threadPoolExecutor.shutdownNow();
            this.threadPoolExecutor = null;
        }
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        Method[] methods = ReflectionUtils.getAllDeclaredMethods(bean.getClass());
        for (Method method : methods) {
            ReloadListener reloadListener = method.getAnnotation(ReloadListener.class);
            if (reloadListener == null) {
                continue;
            }
            int paramCount = method.getParameterCount();
            if (paramCount > 1) {
                log.error("<<ReloadCoordinator>> register tag reload : " + reloadListener.value() + " , param count cannot greater than one !");
                continue;
            }
            String reloadTag = reloadListener.value();
            this.register(reloadTag, new ReloadTarget(bean, method));
        }
        return bean;
    }

    /**
     * 注册reload
     *
     * @param tag
     * @param reloadTarget
     */
    private void register(String tag, ReloadTarget reloadTarget) {
        if (reloadObjectMap.containsKey(tag)) {
            log.error("<<ReloadCoordinator>> register duplicated tag reload : " + tag + " , and it will be cover!");
        }
        reloadObjectMap.put(tag, reloadTarget);
    }

    /**
     * 获取重载对象
     *
     * @return
     */
    public Map<String, ReloadTarget> reloadObjectMap() {
        return this.reloadObjectMap;
    }

}
