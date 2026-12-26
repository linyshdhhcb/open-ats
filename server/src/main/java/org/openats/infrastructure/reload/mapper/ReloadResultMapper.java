package org.openats.infrastructure.reload.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.infrastructure.reload.entity.ReloadResultEntity;
import org.openats.infrastructure.reload.vo.ReloadResultVO;
import org.springframework.stereotype.Component;

/**
 * t_reload_result 数据表dao
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Mapper
public interface ReloadResultMapper extends BaseMapper<ReloadResultEntity> {

    List<ReloadResultVO> query(@Param("tag") String tag);
}
