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
    void addOption(Long interview, java.time.Instant start);
    record Slot(Long optionId, java.time.Instant startsAt, java.time.Instant endsAt, String zoneId,
                String location, boolean selected) {}
    List<Slot> options(Long application);
    Long lockBooking(Long application, Long option);
    Long selected(Long interview);
    boolean conflict(Long interview, Long option);
    int clearBooking(Long interview);
    int selectBooking(Long option);
    int reschedule(Long interview, Long option);
    record ClosureRow(String type, Long id, Long version, String state, Long assignment, String action,
                      boolean finished, Long caseId, String detail) {}
    List<ClosureRow> closure(@Param("company") Long company, @Param("opening") Long opening, @Param("owner") Long owner);

    record ImpactRow(String type, Long id, Long version, String status) {}
    List<ImpactRow> impacts(@Param("company") Long company,
                                                                          @Param("application") Long application);
    record PauseItem(Long id, Long version, Long assignmentId, Long scheduler, Long department) {}
    List<PauseItem> inspect(@Param("company") Long company, @Param("visit") Long visit, @Param("version") Long version);
    record Fact(Long visitId, String attendance, boolean evaluated) {}
    List<Fact> facts(@Param("company") Long company, @Param("visits") List<Long> visits);
    record PendingInterview(Long interviewerEmployeeId, Long interviewerAssignmentId, Long departmentId) {}
    java.util.List<PendingInterview> pendingDuties(org.openats.modules.opening.api.OpeningDuty.Change change);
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
