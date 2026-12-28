package org.openats.modules.application.entity;

import lombok.Data;

@Data
public class PortalAccessEntity {
    private Long accessId;
    private Long applicationId;
    private Long publicationId;
    private Long companyId;
    private Long issuedBy;
    private String email;
    private String pendingEmail;
    private String referenceHash;
    private String proofHash;
    private String newProofHash;
    private String sessionHash;
    private boolean proofLive;
}
