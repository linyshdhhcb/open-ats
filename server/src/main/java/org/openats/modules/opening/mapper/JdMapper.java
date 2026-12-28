package org.openats.modules.opening.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.vo.*;

@Mapper
public interface JdMapper {
    record Prior(Long templateId, Integer revisionNo, Long createdAssignmentId, String contentDigest) {}
    Prior prior(OpeningReceiptEntity key);
    long count(@Param("q") TemplateQueryDTO query);
    List<TemplateVO> page(@Param("q") TemplateQueryDTO query, @Param("offset") long offset);
    TemplateVO latest(@Param("company") Long company, @Param("template") Long template);
    Long nextTemplate();
    int save(@Param("input") SaveTemplateDTO input, @Param("key") OpeningReceiptEntity key,
             @Param("template") Long template, @Param("revision") Integer revision);
    int publish(@Param("input") ReviseJdDTO input, @Param("key") OpeningReceiptEntity key);
    int point(@Param("key") OpeningReceiptEntity key, @Param("expected") Long expected);
    List<JdRevisionVO> history(@Param("company") Long company, @Param("opening") Long opening);
}
