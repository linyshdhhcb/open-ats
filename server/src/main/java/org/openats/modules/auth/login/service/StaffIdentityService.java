package org.openats.modules.auth.login.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.infrastructure.security.authorization.StaffAuthority;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

/** Re-read account status and grants for each authenticated request. */
@RequiredArgsConstructor
public class StaffIdentityService implements StaffIdentityLoader {
    private static final String UNAVAILABLE = "员工账号不可用";
    private final EmployeeDirectory directory;
    private final EmployeeAccess access;

    @Override
    public Authentication load(long employeeId, HttpServletRequest request) {
        if (employeeId <= 0) throw new DisabledException(UNAVAILABLE);
        var account = directory.findById(employeeId);
        if (!activeAccount(employeeId, account)) throw new DisabledException(UNAVAILABLE);
        boolean refresh = LoginProfile.matches(request);
        var grants = refresh ? access.withMenus(account) : access.authorities(account);
        var authorities = new ArrayList<StaffAuthority>();
        addAuthorities(authorities, StaffAuthority.Kind.PERMISSION, grants.permissions());
        addAuthorities(authorities, StaffAuthority.Kind.ROLE, grants.roleCodes());
        var principal = new StaffPrincipal(employeeId, account.getActualName(), account.getAvatar(),
                Boolean.TRUE.equals(account.getAdministratorFlag()), request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
        if (refresh) {
            new LoginProfile(principal, account, grants.menus()).attach(request);
        }
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
    }

    static boolean activeAccount(long employeeId, EmployeeProfile account) {
        return account != null && Long.valueOf(employeeId).equals(account.getEmployeeId())
                && Boolean.FALSE.equals(account.getDisabledFlag()) && Boolean.FALSE.equals(account.getDeletedFlag());
    }

    private static void addAuthorities(List<StaffAuthority> authorities, StaffAuthority.Kind kind, Collection<String> codes) {
        for (String code : codes) {
            if (code != null && !code.isBlank()) authorities.add(new StaffAuthority(kind, code));
        }
    }
}
