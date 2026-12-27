package org.openats.modules.permission.role.vo;

/** 员工分配角色时只需要选项标识和名称。 */
public record AssignableRoleVO(Long roleId, String roleName) {}
