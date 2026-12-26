package org.openats.modules.organization.api;

import java.util.List;
import java.util.Map;

public interface EmployeeDirectory {
    EmployeeProfile findById(Long employeeId);
    EmployeeProfile findByLoginName(String loginName);
    String departmentName(Long departmentId);
    Map<Long, String> departmentNames(List<Long> departmentIds);
    List<Long> departmentTree(Long departmentId);
    List<Long> employeeIds(List<Long> departmentIds);
}
