package org.openats.modules.application.entity;

import lombok.Data;

@Data
public class CaseEventEntity {
    private String disposition;
    private Long companyId;
    private Long caseId;
    private Long actorId;
    private Long assignmentId;
    private String command;
    private String decision;
    private Long decisionVersion;
    private String requestId;
    private String contentDigest;
    private Long sourceVersion;
    private Long targetOpeningVersion;
    private Long targetVersion;
    private String evidenceRef;
    private Long resultApplicationId;
}
