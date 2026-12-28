package org.openats.modules.application.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationEntity {
    private Long companyId;
    private Long actorId;
    private Long portalAccessId;
    private Long receivedBy;
    private Long assignmentId;
    private String requestId;
    private String contentDigest;
    private Long applicationId;
    private Long version;
    private String stage;
    private String sourceStage;
    private Long sourceVisitId;
    private Long resultVisitId;
    private Integer flowVersion;
    private Integer digestVersion;
    private String reasonCode;
    private String command;
    private Long pauseId;
    private String exitReason;
    private String evidenceRef;
    private java.time.Instant verifiedAt;
}
