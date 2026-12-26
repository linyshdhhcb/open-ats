package org.openats.infrastructure.reload;

import jakarta.annotation.Resource;
import java.util.List;
import org.openats.common.util.BeanCopyUtils;
import org.openats.infrastructure.reload.entity.ReloadItemEntity;
import org.openats.infrastructure.reload.entity.ReloadResultEntity;
import org.openats.infrastructure.reload.mapper.ReloadItemMapper;
import org.openats.infrastructure.reload.mapper.ReloadResultMapper;
import org.openats.infrastructure.reload.model.ReloadItem;
import org.openats.infrastructure.reload.model.ReloadResult;
import org.springframework.stereotype.Component;

/**
 * reload 操作
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Component
public class ReloadCommand extends AbstractReloadCommand {

    @Resource
    private ReloadItemMapper reloadItemMapper;

    @Resource
    private ReloadResultMapper reloadResultMapper;

    /**
     * 读取数据库中的热加载项
     *
     * @return List<ReloadItem>
     */
    @Override
    public List<ReloadItem> readReloadItem() {
        List<ReloadItemEntity> reloadItemEntityList = reloadItemMapper.selectList(null);
        return BeanCopyUtils.copyList(reloadItemEntityList, ReloadItem.class);
    }

    /**
     * 保存reload结果
     *
     * @param reloadResult
     */
    @Override
    public void handleReloadResult(ReloadResult reloadResult) {
        ReloadResultEntity reloadResultEntity = BeanCopyUtils.copy(reloadResult, ReloadResultEntity.class);
        reloadResultMapper.insert(reloadResultEntity);
    }
}
