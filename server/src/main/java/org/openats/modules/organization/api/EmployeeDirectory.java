package org.openats.modules.organization.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface EmployeeDirectory {
    EmployeeProfile findById(Long employeeId);
    /** 批量读取成员的姓名、部门和在用状态，不加载联系方式或凭据。 */
    Map<Long, EmployeeProfile> membershipProfiles(Collection<Long> employeeIds);
    EmployeeProfile findByLoginName(String loginName);
    String lockDepartmentName(Long departmentId);
    String departmentName(Long departmentId);
    Map<Long, String> departmentNames(List<Long> departmentIds);
    List<Long> departmentTree(Long departmentId);
    List<Long> employeeIds(List<Long> departmentIds);

    /** 在角色写入事务中锁定可新增授权的员工，返回启用且未删除的 ID。 */
    Set<Long> lockActiveEmployeeIds(Collection<Long> employeeIds);
}
