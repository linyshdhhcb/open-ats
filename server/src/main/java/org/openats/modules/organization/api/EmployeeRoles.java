package org.openats.modules.organization.api;

import java.util.List;

/** 员工管理需要的角色操作。实现由授权模块提供，加入员工保存事务。 */
public interface EmployeeRoles {
    record Assignment(Long employeeId, Long roleId, String roleName) {}

    List<Assignment> findAssignments(List<Long> employeeIds);
    void assign(Long employeeId, List<Long> roleIds);
    void replace(Long employeeId, List<Long> roleIds);
}
