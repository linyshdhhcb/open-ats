package org.openats.modules.application.api;

public interface DraftAccess {
    record Subject(Long companyId, Long openingId, Long actorId, Long assignmentId, Long version) {}
    Subject lockForDraft(Long applicationId);
    Subject lockForIssue(Long applicationId);
    void waitForResponse(Subject subject, Long applicationId, java.time.Instant issuedAt);
}
