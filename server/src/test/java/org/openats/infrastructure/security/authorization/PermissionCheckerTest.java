package org.openats.infrastructure.security.authorization;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.openats.infrastructure.security.authorization.StaffAuthority.Kind.PERMISSION;
import static org.openats.infrastructure.security.authorization.StaffAuthority.Kind.ROLE;

class PermissionCheckerTest {
    private final PermissionChecker permission = new PermissionChecker();
    private final StaffPrincipal employee = new StaffPrincipal(7, "Example", null, false, null, null);
    private final StaffPrincipal admin = new StaffPrincipal(8, "Example", null, true, null, null);

    private void install(Authentication auth) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noContextAnonymousUnauthenticatedAndForeignPrincipalsAreDenied() {
        var grants = List.of(new StaffAuthority(PERMISSION, "fixture:add"), new StaffAuthority(ROLE, "editor"));
        install(null);
        assertDenied();
        install(new AnonymousAuthenticationToken("fixture", admin, grants));
        assertDenied();
        install(UsernamePasswordAuthenticationToken.unauthenticated(admin, null));
        assertDenied();
        install(UsernamePasswordAuthenticationToken.authenticated("7", null, grants));
        assertDenied();
    }

    private void assertDenied() {
        assertNull(permission.currentStaff());
        assertNull(permission.currentStaffId());
        assertFalse(permission.has("fixture:add"));
        assertFalse(permission.hasRole("editor"));
        assertFalse(permission.isAdministrator());
    }

    @Test
    void actionsAndRolesCannotImpersonateEachOtherOrAdministratorStatus() {
        install(UsernamePasswordAuthenticationToken.authenticated(employee, null, List.of(
                new StaffAuthority(PERMISSION, "fixture:read"), new StaffAuthority(ROLE, "fixture:add"),
                new StaffAuthority(ROLE, "admin"), new SimpleGrantedAuthority("PERMISSION_fixture:delete"))));
        assertSame(employee, permission.currentStaff());
        assertEquals(7L, permission.currentStaffId());
        assertTrue(permission.has("fixture:read"));
        assertTrue(permission.hasRole("fixture:add"));
        assertFalse(permission.hasRole("fixture:read"));
        assertFalse(permission.has("fixture:add"));
        assertFalse(permission.has("fixture:delete"));
        assertFalse(permission.has("fixture:READ"));
        assertFalse(permission.isAdministrator());
    }

    @Test
    void wildcardOnGrantedActionOnlyAppliesToMatchingRequests() {
        install(UsernamePasswordAuthenticationToken.authenticated(employee, null, List.of(
                new StaffAuthority(PERMISSION, "system:role:employee:*"))));
        assertTrue(permission.has("system:role:employee:add"));
        assertTrue(permission.has("system:role:employee:batch:delete"));
        assertFalse(permission.has("system:role:menu:add"));
        assertFalse(permission.hasRole("system:role:employee:add"));
        assertFalse(permission.has("system:role:employee:*"));
        assertFalse(permission.has("system:role:employee:add,fixture:write"));
    }

    @Test
    void administratorIsNotAnImplicitMemberOfEveryRole() {
        install(UsernamePasswordAuthenticationToken.authenticated(admin, null, List.of()));
        assertTrue(permission.isAdministrator());
        assertTrue(permission.has("system:employee:add"));
        assertFalse(permission.hasRole("editor"));
        assertFalse(permission.has(null));
        assertFalse(permission.has(" "));
        assertFalse(permission.has("system:employee: add"));
        assertFalse(permission.has("*"));
        assertFalse(permission.hasRole(null));
    }
}
