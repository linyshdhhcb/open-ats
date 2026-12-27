package org.openats.modules.auth.login.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.common.enums.UserTypeEnum;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.MenuItem;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffIdentityServiceTest {
    private final EmployeeDirectory directory = mock(EmployeeDirectory.class);
    private final EmployeeAccess access = mock(EmployeeAccess.class);
    private final StaffIdentityService identities = new StaffIdentityService(directory, access);
    private final PermissionChecker permission = new PermissionChecker();

    private EmployeeProfile account() {
        var account = new EmployeeProfile();
        account.setEmployeeId(7L);
        account.setActualName("Example");
        account.setAvatar("avatar-key");
        account.setDisabledFlag(false);
        account.setDeletedFlag(false);
        account.setAdministratorFlag(false);
        return account;
    }

    private static MockHttpServletRequest ordinaryRequest() {
        return new MockHttpServletRequest("GET", "/employee/queryAll");
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticationContainsOnlyRequestIdentityAndSeparateGrants() {
        var account = account();
        when(directory.findById(7L)).thenReturn(account);
        var actions = MenuItem.declaredActions(1, "system:employee:add,system:role:employee:*");
        when(access.authorities(account)).thenReturn(new EmployeeAccess.Grants(Set.of("editor"), List.of(), actions));

        var request = ordinaryRequest();
        request.setRemoteAddr("192.0.2.1");
        request.addHeader("User-Agent", "test-client");
        var auth = identities.load(7, request);
        assertNull(LoginProfile.take(request));
        verify(directory).findById(7L);
        verify(access).authorities(account);
        verifyNoMoreInteractions(access);
        assertTrue(auth.isAuthenticated());
        assertNull(auth.getCredentials());
        assertNull(auth.getDetails());
        var principal = assertInstanceOf(StaffPrincipal.class, auth.getPrincipal());
        account.setActualName("Changed after lookup");
        account.setAdministratorFlag(true);
        assertEquals(7L, principal.getUserId());
        assertEquals("Example", principal.getUserName());
        assertEquals(UserTypeEnum.ADMIN_EMPLOYEE, principal.getUserType());
        assertEquals("avatar-key", principal.getAvatar());
        assertEquals("192.0.2.1", principal.getIp());
        assertEquals("test-client", principal.getUserAgent());
        assertFalse(principal.getAdministratorFlag());
        SecurityContextHolder.getContext().setAuthentication(auth);
        assertTrue(permission.hasRole("editor"));
        assertTrue(permission.has("system:employee:add"));
        assertTrue(permission.has("system:role:employee:delete"));
        assertFalse(permission.has("editor"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "HEAD"})
    void onlyProfileRefreshLoadsAndSharesNavigationIncludingUnderAContextPath(String method) {
        var account = account();
        var menu = new MenuItem();
        menu.setMenuId(13L);
        var grants = new EmployeeAccess.Grants(Set.of("viewer"), List.of(menu), Set.of("fixture:read"));
        when(directory.findById(7L)).thenReturn(account);
        when(access.withMenus(account)).thenReturn(grants);

        var request = new MockHttpServletRequest(method, "/ats/login/getLoginInfo");
        request.setContextPath("/ats");
        var auth = identities.load(7L, request);
        SecurityContextHolder.getContext().setAuthentication(auth);
        assertTrue(permission.has("fixture:read"));
        assertTrue(permission.hasRole("viewer"));
        assertNull(auth.getCredentials());
        assertNull(auth.getDetails());

        var profile = LoginProfile.take(request);
        assertNotNull(profile);
        assertSame(auth.getPrincipal(), profile.principal());
        assertSame(account, profile.account());
        assertSame(grants.menus(), profile.menus());
        assertNull(LoginProfile.take(request));
        verify(directory).findById(7L);
        verify(access).withMenus(account);
        verifyNoMoreInteractions(directory, access);
    }

    @Test
    void eachRequestRechecksMembershipActionsAndAdministratorStatus() {
        var account = account();
        when(directory.findById(7L)).thenReturn(account);
        when(access.authorities(account))
                .thenReturn(new EmployeeAccess.Grants(Set.of("editor"), List.of(), Set.of("fixture:edit")))
                .thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        var context = SecurityContextHolder.getContext();
        context.setAuthentication(identities.load(7, ordinaryRequest()));
        assertTrue(permission.has("fixture:edit"));
        assertTrue(permission.hasRole("editor"));
        context.setAuthentication(identities.load(7, ordinaryRequest()));
        assertFalse(permission.has("fixture:edit"));
        assertFalse(permission.hasRole("editor"));
        account.setAdministratorFlag(true);
        context.setAuthentication(identities.load(7, ordinaryRequest()));
        assertTrue(permission.isAdministrator());
        account.setDisabledFlag(true);
        assertThrows(DisabledException.class, () -> identities.load(7, ordinaryRequest()));
        verify(directory, times(4)).findById(7L);
        verify(access, times(3)).authorities(account);
        verifyNoMoreInteractions(access);
    }

    @Test
    void missingDeletedDisabledUnknownAndMismatchedProfilesFailBeforeGrantLookup() {
        var disabled = account();
        disabled.setDisabledFlag(true);
        var deleted = account();
        deleted.setDeletedFlag(true);
        var unknown = account();
        unknown.setDeletedFlag(null);
        var other = account();
        other.setEmployeeId(8L);
        when(directory.findById(7L)).thenReturn(null, deleted, disabled, unknown, other);
        String generic = assertThrows(DisabledException.class, () -> identities.load(0, ordinaryRequest())).getMessage();
        for (int i = 0; i < 5; i++) {
            var error = assertThrows(DisabledException.class, () -> identities.load(7, ordinaryRequest()));
            assertEquals(generic, error.getMessage());
        }
        verifyNoInteractions(access);
    }

    @Test
    void grantInfrastructureFailurePropagatesEvenForAnAdministrator() {
        var admin = account();
        admin.setAdministratorFlag(true);
        when(directory.findById(7L)).thenReturn(admin);
        var failure = new IllegalStateException("Grant source unavailable");
        when(access.authorities(admin)).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> identities.load(7, ordinaryRequest())));
    }
}
