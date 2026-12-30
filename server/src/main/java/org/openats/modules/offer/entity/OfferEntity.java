package org.openats.modules.offer.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferEntity {
    private String termsSnapshot;
    private Long originalContent;
    private Integer issueSeq;
    private java.time.Instant deadline;
    private String dispatchState;
    public boolean correcting() { return "EDITING".equals(dispatchState) || "NOTIFIED".equals(dispatchState); }
    private String approvalMode;
    private Integer approvalRound;
    private boolean inReview;
    private Long authorId;
    private Long draftVersion;
    private String revisionRequest;
    private Long offerId;
    private Long companyId;
    private Long openingId;
    private Long applicationId;
    private Long visitId;
    private Long applicationVersion;
    private Long assignmentId;
    private Long createdBy;
    private Long seatId;
    private Integer seatNo;
    private String title;
    private Long departmentId;
    private String departmentName;
    private String location;
    private String seatLocation;
    private BigDecimal amount;
    private String currency;
    private String period;
    private LocalDate agreedDate;
    private Long version;
    private Long contentVersion;
    private String status;
    private Long occupationId;
    private java.time.Instant issuedAt;
    private String ruleVersion;
    private boolean applicationIssued;
    private String workStatus;
    private String handoff;
    private String delayReason;
    private LocalDate requestedDate;
    private boolean planConfirmed;
    private int materialRevision;
    private boolean materialVerified;
    private Long responseId;
    private java.time.Instant respondedAt;
    private Long handlerAssignmentId;
    private Long handlerEmployeeId;
    private Long onboardingId;
    private LocalDate plannedDate;
    private LocalDate actualDate;
    private java.time.Instant verifiedAt;
}
