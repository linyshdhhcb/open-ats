package org.openats.modules.opening.api;

/** 权限来自同一条有效的负责人分工。调用方须在自己的业务事务内核权。 */
public interface ApplicationAccess {
    record ReportJob(Long id, Long company, Long department, String title, boolean detail) {}
    java.util.List<ReportJob> reportJobs();
    enum Operation {
        REGISTER, MATERIAL, BOARD, ADVANCE, RETURN, PAUSE, RESUME, WITHDRAW, ELIMINATE, REACTIVATE,
        SCHEDULE, DRAFT, ISSUE, PREVIEW_MIGRATION, MIGRATE, PREVIEW_REVERT, REVERT_FLOW
    }

    /** A restricted scope requires a matching application reader row before any resource is visible. */
    record Scope(Long companyId, Long actorId, Long assignmentId, boolean contact, boolean reuse,
                 boolean advance, boolean restricted, java.util.List<Long> readerIds, Long departmentId, boolean accepting,
                 Long flowRevisionId, boolean schedule, boolean draft, java.util.List<String> actions, java.time.Instant lastClosedAt) {}
    java.util.Set<Long> assigned(Scope scope, Long opening, String type, java.util.List<Long> ids);
    boolean continues(Long company, Long opening, String type, Long object, Long assignment);
    java.util.List<Long> confidentialOpenings(Long company);
    boolean lockSeat(Long company, Long opening, Long seat);
    Scope applicationScope(Long openingId, Operation operation);
    java.util.List<Long> scheduledOpenings(Long company, Long actor, java.util.List<Long> assignments);
}
