package org.openats.modules.candidate.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.candidate.api.CandidateMaterials.Submission;
import org.openats.modules.candidate.entity.ResumeEntity;

@Mapper
public interface CandidateMapper {
    int insertCandidate(@Param("company") Long company, @Param("actor") Long actor,
                        @Param("input") Submission input, @Param("row") ResumeEntity row);
    String lockName(@Param("company") Long company, @Param("candidate") Long candidate);
    int insertResume(@Param("company") Long company, @Param("actor") Long actor,
                     @Param("input") Submission input, @Param("row") ResumeEntity row);
    List<ResumeEntity> snapshots(@Param("company") Long company, @Param("ids") List<Long> ids,
                                 @Param("contact") boolean contact);
}
