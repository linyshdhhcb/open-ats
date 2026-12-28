package org.openats.modules.application.api;

/** Called inside scheduling transactions. A null version means the current stage is not interview. */
public interface InterviewAccess extends VisitAccess {
    record InterviewSubject(Long companyId, Long openingId, Long departmentId,
                            Long actorId, Long assignmentId, Long version, Long visitId, Integer flowVersion) {}
    InterviewSubject lockForSchedule(Long id);
}
