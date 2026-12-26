package org.openats.infrastructure.reload;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.reload.dto.ReloadDTO;
import org.openats.infrastructure.reload.entity.ReloadItemEntity;
import org.openats.infrastructure.reload.mapper.ReloadItemMapper;
import org.openats.infrastructure.reload.mapper.ReloadResultMapper;
import org.openats.infrastructure.reload.vo.ReloadItemVO;
import org.openats.infrastructure.reload.vo.ReloadResultVO;
import org.springframework.stereotype.Service;

/**
 * reload (内存热加载、钩子等)
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class ReloadService {

    @Resource
    private ReloadItemMapper reloadItemMapper;

    @Resource
    private ReloadResultMapper reloadResultMapper;

    /**
     * 查询
     *
     * @return
     */
    public ApiResponse<List<ReloadItemVO>> query() {
        List<ReloadItemVO> list = reloadItemMapper.query();
        return ApiResponse.ok(list);
    }

    public ApiResponse<List<ReloadResultVO>> queryReloadItemResult(String tag) {
        List<ReloadResultVO> reloadResultList = reloadResultMapper.query(tag);
        return ApiResponse.ok(reloadResultList);
    }

    /**
     * 通过标签更新标识符
     *
     * @param reloadForm
     * @return
     */
    public ApiResponse<String> updateByTag(ReloadDTO reloadForm) {
        ReloadItemEntity reloadItemEntity = reloadItemMapper.selectByTag(reloadForm.getTag());
        if (null == reloadItemEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        reloadItemEntity.setIdentification(reloadForm.getIdentification());
        reloadItemEntity.setUpdateTime(LocalDateTime.now());
        reloadItemEntity.setArgs(reloadForm.getArgs());
        reloadItemMapper.updateById(reloadItemEntity);
        return ApiResponse.ok();
    }
}
