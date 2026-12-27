package org.openats.modules.recruiting.entity;

import lombok.Data;

@Data
public class ReceiptEntity {
    private Long companyId;
    private Long actorId;
    private String command;
    private String requestId;
    private String contentDigest;
    private Long assignmentId;
    private Long version;
}
