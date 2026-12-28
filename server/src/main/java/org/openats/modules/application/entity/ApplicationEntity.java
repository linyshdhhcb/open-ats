package org.openats.modules.application.entity;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApplicationEntity {
    private Long applicationId;
    private Long companyId;
    private Long openingId;
    private Long candidateId;
    private Long resumeId;
    private String sourceCode;
    private String sourceName;
    private LocalDate appliedDate;
    private String precision;
    private Instant appliedAt;
    private Instant acceptedAt;
    private Instant createdAt;
    private String entryMode;
    private String stage;
    private Long visitId;
    private Long terminalVisitId;
    private String terminalSourceStage;
    private Instant terminalAt;
    private Instant terminalRecordedAt;
    private String terminalReasonCode;
    private boolean closedPeriod;
    private boolean corrected;
    private boolean withdrawalPending;
    private Long pauseId;
    private Long handlerAssignmentId;
    private String resumeCondition;
    private LocalDate reviewDate;
    private Integer flowVersion;
    private String stageLabel;
    private Long version;
    private Instant enteredAt;
}
