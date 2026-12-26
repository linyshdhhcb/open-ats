package org.openats.infrastructure.reload.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.infrastructure.reload.entity.ReloadItemEntity;
import org.openats.infrastructure.reload.vo.ReloadItemVO;

/**
 * t_reload_item 数据表dao
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Mapper
public interface ReloadItemMapper extends BaseMapper<ReloadItemEntity> {

    List<ReloadItemVO> query();

    ReloadItemEntity selectByTag(@Param("tag") String tag);
}
