package org.openats.modules.interview.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.interview.dto.InterviewQueryDTO;
import org.openats.modules.interview.dto.InterviewResultDTO;
import org.openats.modules.interview.entity.InterviewEntity;
import org.openats.modules.interview.entity.InterviewReceiptEntity;

@Mapper
public interface InterviewMapper {
    record Visibility(Long actor, List<Long> schedulers, List<Long> openings, List<Long> interviewers) {}
    long count(@Param("q") InterviewQueryDTO q, @Param("v") Visibility scope);
    List<InterviewEntity> page(@Param("q") InterviewQueryDTO q, @Param("v") Visibility scope, @Param("offset") long offset);
    InterviewEntity subject(@Param("id") Long participationId);
    InterviewEntity lock(@Param("id") Long participationId);
    int schedule(InterviewEntity row);
    int participate(InterviewEntity row);
    int attend(@Param("input") InterviewResultDTO input, @Param("actor") Long actor);
    int markEvaluated(@Param("input") InterviewResultDTO input, @Param("actor") Long actor);
    int evaluate(@Param("input") InterviewResultDTO input, @Param("actor") Long actor);
    InterviewReceiptEntity receipt(InterviewReceiptEntity key);
    int remember(InterviewReceiptEntity key);
}
