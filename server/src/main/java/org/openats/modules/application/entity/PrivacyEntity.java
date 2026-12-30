package org.openats.modules.application.entity;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class PrivacyEntity {
    private Long requestId, companyId, departmentId, applicationId, accessId, candidateId;
    private Long registeredBy, registeredAssignmentId, handlerId, handlerAssignmentId, version, ruleId;
    private String requestType, purpose, channel, verificationRef, status, recipientRef, copyDigest;
    private Instant verifiedAt, createdAt, dueAt, recheckAt, availableUntil, retainUntil, restoreUntil;
}
