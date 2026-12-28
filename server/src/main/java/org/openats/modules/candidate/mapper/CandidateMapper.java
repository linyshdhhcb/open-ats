package org.openats.modules.candidate.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.candidate.api.CandidateMaterials.Submission;
import org.openats.modules.candidate.entity.ResumeEntity;

@Mapper
public interface CandidateMapper {
    int copyOriginal(Long company, Long resume, Long opening, Long assignment, Long actor, String asset);
    int stage(org.openats.modules.candidate.api.CandidateMaterials.Upload input);
    String available(@Param("asset") String asset, @Param("company") Long company, @Param("opening") Long opening,
                     @Param("assignment") Long assignment, @Param("actor") Long actor);
    String original(@Param("company") Long company, @Param("resume") Long resume, @Param("download") boolean download);
    List<Long> matchingResumes(Long company, String email);
    String portalFile(@Param("access") Long access, @Param("asset") String asset, @Param("bind") boolean bind);
    int expire();
    int insertCandidate(@Param("company") Long company, @Param("actor") Long actor,
                        @Param("input") Submission input, @Param("row") ResumeEntity row);
    String lockName(@Param("company") Long company, @Param("candidate") Long candidate);
    int insertResume(@Param("company") Long company, @Param("actor") Long actor,
                     @Param("input") Submission input, @Param("row") ResumeEntity row);
    List<ResumeEntity> snapshots(@Param("company") Long company, @Param("ids") List<Long> ids,
                                 @Param("contact") boolean contact);
}
