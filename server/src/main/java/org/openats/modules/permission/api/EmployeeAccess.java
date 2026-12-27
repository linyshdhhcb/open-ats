package org.openats.modules.permission.api;

import java.util.List;
import java.util.Set;
import org.openats.modules.organization.api.EmployeeProfile;

/** Account snapshots come from the employee directory after identity verification. */
public interface EmployeeAccess {
    record Grants(Set<String> roleCodes, List<MenuItem> menus, Set<String> permissions) {}

    /** Request authorization only. No navigation data is loaded. */
    Grants authorities(EmployeeProfile account);

    /** Login and profile refresh derive permissions from the same ordered menu rows as the response. */
    Grants withMenus(EmployeeProfile account);
}
