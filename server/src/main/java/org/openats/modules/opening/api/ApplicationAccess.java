package org.openats.modules.opening.api;

/** 权限来自同一条有效的负责人分工。调用方须在自己的业务事务内核权。 */
public interface ApplicationAccess {
    record Scope(Long companyId, Long actorId, Long assignmentId, boolean contact, boolean reuse) {}
    Scope applicationScope(Long openingId, boolean writing);
}
