package org.openats.modules.opening.api;

/** 权限来自同一条有效的负责人分工。调用方须在自己的业务事务内核权。 */
public interface ApplicationAccess {
    enum Operation { REGISTER, MATERIAL, BOARD, ADVANCE, SCHEDULE, DRAFT, ISSUE }

    /** A restricted scope requires a matching application reader row before any resource is visible. */
    record Scope(Long companyId, Long actorId, Long assignmentId, boolean contact, boolean reuse,
                 boolean advance, boolean restricted, java.util.List<Long> readerIds, Long departmentId) {}
    Scope applicationScope(Long openingId, Operation operation);
    java.util.List<Long> scheduledOpenings(Long company, Long actor, java.util.List<Long> assignments);
}
