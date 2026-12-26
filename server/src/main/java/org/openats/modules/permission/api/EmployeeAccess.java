package org.openats.modules.permission.api;

import java.util.List;
import java.util.Set;

public interface EmployeeAccess {
    record Grants(Set<String> roleCodes, List<MenuItem> menus, Set<String> permissions) {}

    Grants forEmployee(Long employeeId);
}
