package org.openats.modules.offer.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferEntity {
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
    private Long responseId;
    private java.time.Instant respondedAt;
    private Long handlerAssignmentId;
    private Long handlerEmployeeId;
    private Long onboardingId;
    private LocalDate plannedDate;
    private LocalDate actualDate;
    private java.time.Instant verifiedAt;
}
