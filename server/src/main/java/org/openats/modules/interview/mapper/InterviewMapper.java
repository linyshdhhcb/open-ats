package org.openats.modules.interview.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.interview.vo.ReviewSummaryVO;
import org.openats.modules.interview.dto.InterviewQueryDTO;
import org.openats.modules.interview.dto.InterviewResultDTO;
import org.openats.modules.interview.entity.InterviewEntity;
import org.openats.modules.interview.entity.InterviewReceiptEntity;

@Mapper
public interface InterviewMapper {
    record InvitationSubject(Long applicationId, Long departmentId, Long assignmentId, boolean confidential,
                             Long version, Integer roundNo) {}
    record Contact(Long accessId, Long consentId, String address) {}
    Long lockInvitationCompany(Long company);
    InvitationSubject invitationSubject(Long company, Long actor, Long interview);
    boolean awaitingBooking(Long application, Long interview);
    Contact verifiedContact(Long company, Long application);

    void addOption(Long interview, java.time.Instant start);
    record Slot(Long optionId, java.time.Instant startsAt, java.time.Instant endsAt, String zoneId,
                String location, boolean selected, int roundNo, long arrangementVersion) {}
    List<Integer> cancelledRounds(Long application);
    List<Slot> options(Long application);
    Long lockBooking(Long application, Long option);
    Long selected(Long interview);
    Long lockBookingCompany(Long application, Long option);
    boolean paused(Long visit);
    record BookingSlot(Long companyId, java.time.Instant startsAt, java.time.Instant endsAt, long arrangementVersion) {}
    BookingSlot slot(Long option);
    boolean overlaps(Long company, Long application, List<Long> employees, Long except,
                     java.time.Instant start, java.time.Instant end);
    List<Long> participants(Long interview);
    int cancel(Long interview);
    int retireOptions(Long interview);
    int move(Long interview, java.time.Instant start, java.time.Instant end, String zone, Long assignment);
    int invalidateParticipationVersions(Long interview);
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
    record Fact(Long visitId, int roundNo, Long participationId, Long version, String reviewerName,
                String attendance, boolean evaluated, boolean waived, long submittedInRound) {}
    int recordWaivers(Long company, Long actor, String requestId, Long visit,
                      List<org.openats.modules.application.api.VisitFacts.ReviewWaiver> waivers);
    List<Fact> facts(@Param("company") Long company, @Param("visits") List<Long> visits);
    Long successorEmployee(org.openats.modules.opening.api.OpeningDuty.Change change);
    record PendingInterview(Long interviewId, Long interviewerEmployeeId, Long interviewerAssignmentId, Long departmentId) {}
    java.util.List<PendingInterview> pendingDuties(org.openats.modules.opening.api.OpeningDuty.Change change);
    record Visibility(Long actor, List<Long> schedulers, List<Long> openings, List<Long> interviewers) {}
    long count(@Param("q") InterviewQueryDTO q, @Param("v") Visibility scope);
    List<InterviewEntity> page(@Param("q") InterviewQueryDTO q, @Param("v") Visibility scope, @Param("offset") long offset);
    Long companyOfInterview(Long interview);
    String summaryScope(Long interview, Visibility v);
    List<ReviewSummaryVO.Entry> reviewEntries(Long company, Long interview, Long actor, boolean owner);
    InterviewEntity subject(@Param("id") Long participationId);
    InterviewEntity lock(@Param("id") Long participationId);
    int schedule(InterviewEntity row);
    int participate(InterviewEntity row);
    int attend(@Param("input") InterviewResultDTO input, @Param("actor") Long actor);
    List<ReviewSummaryVO.Correction> corrections(Long company, Long interview, Long actor, boolean owner);
    boolean peerSharing(Long interview);
    int draft(InterviewResultDTO input, Long actor, String answers);
    int correct(InterviewResultDTO input, Long actor, String answers);
    int markEvaluated(@Param("input") InterviewResultDTO input, @Param("actor") Long actor);
    int evaluate(@Param("input") InterviewResultDTO input, @Param("actor") Long actor, @Param("answers") String answers);
    InterviewReceiptEntity receipt(InterviewReceiptEntity key);
    int remember(InterviewReceiptEntity key);
}
