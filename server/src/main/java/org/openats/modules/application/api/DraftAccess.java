package org.openats.modules.application.api;

public interface DraftAccess extends VisitAccess {
    record Subject(Long companyId, Long openingId, Long actorId, Long assignmentId, Long version, Long visitId, Integer flowVersion) {}
    Subject lockForDraft(Long applicationId, Long seatId);
    Subject lockForIssue(Long applicationId, Long seatId);
    boolean lockForDisposition(Long company, Long applicationId);
    void waitForResponse(Subject subject, Long applicationId, java.time.Instant issuedAt);
    record Transition(Long company, Long application, Long actor, Long assignment, String before, String after, java.time.Instant at, java.time.Instant factAt) {}
    boolean withdrawalPending(Long company, Long application);
    void transition(Transition change);
}
