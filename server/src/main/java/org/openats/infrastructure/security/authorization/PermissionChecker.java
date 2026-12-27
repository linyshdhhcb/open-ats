package org.openats.infrastructure.security.authorization;

import org.openats.common.model.CurrentStaff;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.PatternMatchUtils;

/** Identity and authorization use the same authenticated Spring Security principal. */
public final class PermissionChecker implements CurrentStaff {
    @Override
    public StaffPrincipal currentStaff() {
        Authentication auth = staffAuthentication();
        return auth == null ? null : (StaffPrincipal) auth.getPrincipal();
    }

    public boolean has(String permission) {
        if (!isConcreteCode(permission)) return false;
        Authentication auth = staffAuthentication();
        if (auth == null) return false;
        if (isAdministrator(auth)) return true;
        for (var authority : auth.getAuthorities()) {
            if (authority instanceof StaffAuthority grant
                    && grant.kind() == StaffAuthority.Kind.PERMISSION
                    && PatternMatchUtils.simpleMatch(grant.code(), permission)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasRole(String roleCode) {
        if (!isConcreteCode(roleCode)) return false;
        Authentication auth = staffAuthentication();
        return auth != null && auth.getAuthorities().contains(new StaffAuthority(StaffAuthority.Kind.ROLE, roleCode));
    }

    public boolean isAdministrator() {
        Authentication auth = staffAuthentication();
        return auth != null && isAdministrator(auth);
    }

    private static Authentication staffAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth instanceof UsernamePasswordAuthenticationToken && auth.isAuthenticated()
                && auth.getPrincipal() instanceof StaffPrincipal ? auth : null;
    }

    private static boolean isAdministrator(Authentication auth) {
        return Boolean.TRUE.equals(((StaffPrincipal) auth.getPrincipal()).getAdministratorFlag());
    }

    // A wildcard is valid on a stored grant, never as a requested action.
    private static boolean isConcreteCode(String code) {
        return code != null && !code.isBlank() && code.indexOf('*') < 0 && code.indexOf(',') < 0
                && code.chars().noneMatch(Character::isWhitespace);
    }
}
