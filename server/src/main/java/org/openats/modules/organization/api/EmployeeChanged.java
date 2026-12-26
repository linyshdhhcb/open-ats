package org.openats.modules.organization.api;

/** 已持久化的资料变动。停用或删除还需注销会话。 */
public record EmployeeChanged(Long employeeId, boolean revokeSessions) {}
