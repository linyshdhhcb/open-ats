package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.dto.FlowQueryDTO;
import org.openats.modules.application.entity.*;

@Mapper
public interface FlowMapper {
    long count(@Param("q") FlowQueryDTO query);
    List<FlowEntity> page(@Param("q") FlowQueryDTO query, @Param("offset") long offset);
    List<FlowEntity> summaries(@Param("company") Long company, @Param("ids") List<Long> ids);
    FlowEntity byVersion(@Param("company") Long company, @Param("number") Integer number);
    FlowEntity summary(@Param("company") Long company, @Param("id") Long id);
    FlowEntity detail(@Param("company") Long company, @Param("id") Long id);
    Integer nextVersion(@Param("company") Long company);
    int create(@Param("r") FlowEntity row, @Param("k") FlowCommandEntity key);
    int edit(@Param("r") FlowEntity row, @Param("k") FlowCommandEntity key);
    int decide(@Param("r") FlowEntity row, @Param("k") FlowCommandEntity key);
    FlowCommandEntity prior(FlowCommandEntity key);
    int remember(FlowCommandEntity key);
}
