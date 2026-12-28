package org.openats.modules.application.entity;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Data;

@Data
public class CaseEntity {
    private Long caseId;
    private String caseType;
    private String correctionReason;
    private Long createdBy;
    private Long decidedBy;
    private String evidenceRef;
    private LocalDate appliedDate;
    private LocalDate adjustedDate;
    private Instant effectiveAt;
    private String stage;
    private Long companyId;
    private Long sourceOpeningId;
    private Long sourceApplicationId;
    private Long sourceVersion;
    private Long targetOpeningId;
    private Long targetOpeningVersion;
    private Long targetApplicationId;
    private Long candidateId;
    private String status;
    private Long version;
    private Long verifiedOpeningVersion;
    private String sourceSystem;
    private String submissionKey;
    private Instant createdAt;
    private Instant verifiedAt;
    private LocalDate intentDate;
    private String precision;
    private Instant intentAt;
    private Instant expiresAt;
    private String intentEvidenceRef;
}
