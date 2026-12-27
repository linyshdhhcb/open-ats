package org.openats.modules.offer.entity;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferActionEntity {
    private Long companyId;
    private Long offerId;
    private Long actorId;
    private Long assignmentId;
    private Long version;
    private Long occupationId;
    private String operation;
    private String requestId;
    private String contentDigest;
    private String evidence;
    private Long previousAssignmentId;
    private Long nextAssignmentId;
    private Instant recordedAt;
}
