package org.openats.modules.application.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationEntity {
    private Long companyId;
    private Long actorId;
    private Long assignmentId;
    private String requestId;
    private String contentDigest;
    private Long applicationId;
    private Long version;
    private String stage;
}
