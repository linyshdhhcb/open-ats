package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.dto.CaseDecisionDTO;
import org.openats.modules.application.dto.CasePageDTO;
import org.openats.modules.application.entity.CaseEntity;
import org.openats.modules.application.entity.CaseEventEntity;
import org.openats.modules.application.vo.CaseExistingVO;

@Mapper
public interface ApplicationCaseMapper {
    long count(@Param("company") Long company, @Param("q") CasePageDTO query);
    List<CaseEntity> list(@Param("company") Long company, @Param("q") CasePageDTO query, @Param("offset") long offset);
    CaseEntity find(@Param("company") Long company, @Param("id") Long id, @Param("lock") boolean lock);
    boolean pending(@Param("type") String type, @Param("company") Long company, @Param("source") Long source, @Param("target") Long target);
    List<org.openats.modules.application.vo.CaseEventVO> events(@Param("company") Long company,
            @Param("id") Long id, @Param("source") boolean source);
    boolean submitted(CaseEntity row);
    List<Long> lockApplications(@Param("company") Long company, @Param("ids") List<Long> ids);
    List<CaseExistingVO> existing(CaseEntity row);
    CaseEventEntity prior(CaseEventEntity event);
    Long create(@Param("input") org.openats.modules.application.dto.CaseCreateDTO input, @Param("event") CaseEventEntity event, @Param("source") Long source, @Param("target") Long target);
    int decide(@Param("event") CaseEventEntity event, @Param("input") Object input, @Param("status") String status);
    boolean replaced(@Param("company") Long company, @Param("id") Long id);
    long countMetric(@Param("raw") boolean raw, @Param("company") Long company, @Param("opening") Long opening,
                      @Param("month") java.time.LocalDate month, @Param("asOf") java.time.Instant asOf);
    int closePause(@Param("e") CaseEventEntity e, @Param("id") Long id, @Param("assignment") Long assignment);
    int closeVisit(@Param("e") CaseEventEntity e, @Param("id") Long id, @Param("assignment") Long assignment);
    int markCorrected(@Param("row") CaseEntity row, @Param("active") boolean active);
    int record(CaseEventEntity event);
}
