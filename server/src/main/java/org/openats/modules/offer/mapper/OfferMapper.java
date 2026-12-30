package org.openats.modules.offer.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.offer.entity.OfferEntity;

@Mapper
public interface OfferMapper {
    List<org.openats.modules.offer.dto.OfferConfigDTO> catalog(@Param("company") Long company);
    int publish(@Param("c") org.openats.modules.offer.dto.OfferConfigDTO config,
                @Param("assignment") Long assignment, @Param("actor") Long actor);
    int revise(@Param("r") OfferEntity row);
    List<OfferEntity> history(@Param("id") Long id);
    record Review(Long offerId, Integer roundNo, Long contentVersion, String ruleVersion, Long submitterId,
                  Long reviewerId, Long reviewerAssignment, Long taskVersion) {}
    int dispatch(@Param("r") OfferEntity row,@Param("seq") int seq,@Param("request") String request);
    java.time.Instant now();
    int handoff(@Param("r") OfferEntity row,@Param("actor") Long actor,@Param("batch") String batch,
                @Param("channel") String channel,@Param("reason") String reason,@Param("digest") String digest);
    boolean imported(@Param("id") Long onboarding,@Param("batch") String batch,@Param("actor") Long actor);

    record PlanRow(Long offerId,Long version,java.time.LocalDate plannedDate,java.time.LocalDate requestedDate,
                   boolean planConfirmed,int materialRevision,boolean materialVerified) {
        public org.openats.modules.application.api.Joining.Plan view() {
            return new org.openats.modules.application.api.Joining.Plan(offerId,version,plannedDate,requestedDate,
                    planConfirmed,materialRevision,materialVerified);
        }
    }
    PlanRow plan(@Param("application") Long application);
    int updatePlan(@Param("r") OfferEntity row,@Param("c") org.openats.modules.application.api.Joining.Command command);
    int joiningEvent(@Param("r") OfferEntity row,@Param("c") org.openats.modules.application.api.Joining.Command command,
                     @Param("actor") Long actor,@Param("access") Long access,@Param("document") byte[] document);
    String document(@Param("id") Long onboarding,@Param("revision") Integer revision);
    int expire();
    int dispatchState(@Param("r") OfferEntity row,@Param("state") String state);
    int bump(@Param("r") OfferEntity row);
    record Followup(String requestDigest, Long resultVersion) {}
    Followup followup(@Param("id") Long id,@Param("actor") Long actor,@Param("request") String request);
    int event(@Param("r") OfferEntity row,@Param("actor") Long actor,@Param("request") String request,
              @Param("op") String operation,@Param("evidence") String evidence,@Param("digest") String digest);
    record Verdict(Integer roundNo, Long taskVersion, Long contentVersion, Long submitterId, Long reviewerId,
                   Long reviewerAssignment, String ruleVersion, String status, String reason, String requestId) {}
    Verdict latest(@Param("id") Long id);
    int decide(@Param("d") org.openats.modules.offer.dto.OfferDecisionDTO input,@Param("actor") Long actor);
    int nextRound(@Param("id") Long id);
    boolean usedReviewKey(@Param("id") Long id,@Param("actor") Long actor,@Param("request") String request);
    Review pending(@Param("id") Long id);
    Review replayReview(@Param("input") org.openats.modules.offer.dto.OfferSubmitDTO input, @Param("actor") Long actor);
    @lombok.Getter
    @lombok.Setter
    class AssignedReview extends OfferEntity {
        private Integer roundNo;
        private Long taskVersion;
        private Long reviewerAssignment;
        private Long submitterId;
    }
    List<AssignedReview> assigned(@Param("company") Long company,@Param("actor") Long actor);
    int supersede(@Param("id") Long id);
    int sendReview(@Param("task") Review task, @Param("company") Long company,@Param("assignment") Long assignment);
    int moveReview(@Param("task") Review task);
    int reviewEvent(@Param("task") Review task, @Param("actor") Long actor,@Param("previous") Long previous,
                    @Param("input") org.openats.modules.offer.dto.OfferSubmitDTO input);
    record ClosureRow(String type, Long id, Long version, String state, Long assignment, String action,
                      boolean finished, Long caseId, String detail) {}
    List<ClosureRow> closure(@Param("company") Long company, @Param("opening") Long opening, @Param("owner") Long owner);

    record ImpactRow(String type, Long id, Long version, String status) {}
    List<ImpactRow> impacts(@Param("company") Long company,
                                                                          @Param("application") Long application);
    record PauseItem(Long id, Long version, Long assignmentId) {}
    List<PauseItem> inspect(@Param("company") Long company, @Param("visit") Long visit, @Param("version") Long version);
    record Commitment(Long seatId, Long applicationId, Long offerId, Long occupationId, String groupCode, Long arrivalId) {}
    List<Commitment> commitments(@Param("company") Long company, @Param("seats") List<Long> seats);
    record ReleaseDuty(Long employeeId, Long assignmentId, Long departmentId) {}
    List<ReleaseDuty> pendingReleases(org.openats.modules.opening.api.OpeningDuty.Change change);
    List<String> pendingDuties(org.openats.modules.opening.api.OpeningDuty.Change change);
    OfferEntity lock(@Param("id") Long id);
    OfferEntity replay(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    int markIssued(@Param("r") OfferEntity row);
    int recordIssue(@Param("r") OfferEntity row, @Param("request") String request);
    int create(@Param("r") OfferEntity row, @Param("request") String request);
    int content(@Param("r") OfferEntity row);
    OfferEntity prior(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    OfferEntity find(@Param("id") Long id);
    record Scope(Long company, List<Long> ids, List<Long> handlers, List<Long> confidential,
                 List<Long> confidentialHandlers, List<Long> departments,
                 boolean allDepartments, Long opening, String workStatus) {}
    long count(@Param("s") Scope scope);
    List<OfferEntity> page(@Param("s") Scope scope, @Param("limit") int limit, @Param("offset") long offset);
}
