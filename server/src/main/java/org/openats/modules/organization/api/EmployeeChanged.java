package org.openats.modules.organization.api;

/** 员工资料或凭据变动。停用、删除或更换密码需在提交后注销该员工的会话。 */
public record EmployeeChanged(Long employeeId, boolean revokeSessions) {}
