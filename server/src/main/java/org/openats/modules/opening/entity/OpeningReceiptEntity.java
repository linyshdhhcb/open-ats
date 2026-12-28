package org.openats.modules.opening.entity;

import lombok.Data;

@Data
public class OpeningReceiptEntity {
    private Long previousHandlerAssignmentId;
    private Long nextHandlerAssignmentId;
    private Long companyId;
    private Long actorId;
    private String command;
    private String requestId;
    private String contentDigest;
    private Long openingId;
    private Long version;
    private Long assignmentId;
    private Long periodId;
    private String reason;
    private String beforeStatus;
    private String afterStatus;
    private String resultType;
    private Long resultId;
    private Long resultVersion;
}
