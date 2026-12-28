package org.openats.modules.application.entity;

import lombok.Data;

@Data
public class FlowCommandEntity {
    private Long companyId;
    private Long actorId;
    private Long assignmentId;
    private String requestId;
    private String command;
    private String contentDigest;
    private Long flowRevisionId;
    private Integer flowVersion;
    private Long version;
}
