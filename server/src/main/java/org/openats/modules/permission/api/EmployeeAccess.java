package org.openats.modules.permission.api;

import java.util.List;
import java.util.Set;
import org.openats.modules.organization.api.EmployeeProfile;

/** Account snapshots come from the employee directory after identity verification. */
public interface EmployeeAccess {
    record Grants(Set<String> roleCodes, List<MenuItem> menus, Set<String> permissions) {}

    /** Request authorization only. No navigation data is loaded. */
    Grants authorities(EmployeeProfile account);

    /** Recheck a recipient's effective actions without creating a staff session. */
    default java.util.function.Predicate<String> permitted(EmployeeProfile account) {
        if (account == null || !Boolean.FALSE.equals(account.getDisabledFlag())
                || !Boolean.FALSE.equals(account.getDeletedFlag())) return action -> false;
        if (Boolean.TRUE.equals(account.getAdministratorFlag())) return action -> true;
        var permissions = authorities(account).permissions();
        return action -> permissions.stream().anyMatch(pattern ->
                org.springframework.util.PatternMatchUtils.simpleMatch(pattern, action));
    }

    /** Login and profile refresh derive permissions from the same ordered menu rows as the response. */
    Grants withMenus(EmployeeProfile account);
}
