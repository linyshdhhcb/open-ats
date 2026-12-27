package org.openats.modules.opening.entity;

import lombok.Data;

@Data
public class OpeningReceiptEntity {
    private Long companyId;
    private Long actorId;
    private String command;
    private String requestId;
    private String contentDigest;
    private Long openingId;
    private Long version;
}
