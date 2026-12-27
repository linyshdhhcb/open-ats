package org.openats.modules.auth.login.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.util.IpAddressUtils;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.infrastructure.security.encryption.service.ApiEncryptService;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.history.vo.LoginLogVO;
import org.openats.modules.auth.login.controller.LoginController;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.auth.security.service.PasswordService;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {
    @Mock EmployeeDirectory directory;
    @Mock EmployeeAccess access;
    @Mock LoginLogService logs;
    @Mock PasswordService passwords;
    @Mock StaffSessions sessions;
    private LoginService service;

    private final LoginController controller = new LoginController();
    private final StaffPrincipal user = new StaffPrincipal(42, "Synthetic", null, false, "192.0.2.1", "test-client");
    private final String token = "a".repeat(64);

    @BeforeEach
    void setup() {
        var results = new LoginResultAssembler(directory, access, logs, passwords);
        service = new LoginService(directory, mock(EmployeeCredentials.class), mock(CaptchaService.class), logs,
                results, mock(LoginAttemptService.class), mock(ApiEncryptService.class), mock(SecurityPolicy.class),
                mock(LoginCodeSender.class), mock(RedisService.class), sessions);
        ReflectionTestUtils.setField(controller, "loginService", service);
        ReflectionTestUtils.setField(controller, "identity", new PermissionChecker());
    }

    private MockHttpServletRequest request() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private MockHttpServletRequest authenticatedRefresh() {
        var request = request();
        request.setMethod("GET");
        request.setRequestURI("/login/getLoginInfo");
        request.setRemoteAddr("192.0.2.1");
        request.addHeader("User-Agent", "test-client");
        var auth = new StaffIdentityService(directory, access).load(42L, request);
        SecurityContextHolder.getContext().setAuthentication(auth);
        return request;
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void refreshUsesCurrentProfileDepartmentAndGrantsWithoutMutatingTheSource() {
        var profile = new EmployeeProfile();
        profile.setEmployeeId(42L);
        profile.setLoginName("synthetic");
        profile.setActualName("Current name");
        profile.setDepartmentId(7L);
        profile.setAvatar("private/common/example.png");
        profile.setDisabledFlag(false);
        profile.setDeletedFlag(false);
        when(directory.findById(42L)).thenReturn(profile);
        when(directory.departmentName(7L)).thenReturn("Test team", "Renamed team");
        var last = new LoginLogVO();
        last.setLoginIp("192.0.2.7");
        last.setLoginIpRegion("Fixture region");
        last.setUserAgent("previous-client");
        last.setCreateTime(LocalDateTime.of(2026, 1, 2, 3, 4));
        when(logs.queryLastByUserId(42L, UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS))
                .thenReturn(last).thenReturn(null);
        when(passwords.checkNeedChangePassword(UserTypeEnum.ADMIN_EMPLOYEE.getValue(), 42L)).thenReturn(true, false);
        var item = new MenuItem();
        when(access.withMenus(profile)).thenReturn(
                new EmployeeAccess.Grants(Set.of("reviewer"), List.of(item), Set.of("test:review")),
                new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));

        var request = authenticatedRefresh();
        var result = controller.getLoginInfo(request).getData();
        assertNull(LoginProfile.take(request));
        assertEquals(token, result.getToken());
        assertFalse(result.toString().contains(token));
        assertEquals(42L, result.getUserId());
        assertEquals("Current name", result.getUserName());
        assertEquals(UserTypeEnum.ADMIN_EMPLOYEE, result.getUserType());
        assertEquals("synthetic", result.getLoginName());
        assertEquals("Test team", result.getDepartmentName());
        assertEquals("/support/file/avatar", result.getAvatar());
        assertEquals("private/common/example.png", profile.getAvatar());
        assertEquals("192.0.2.1", result.getIp());
        assertEquals("test-client", result.getUserAgent());
        assertEquals("192.0.2.7", result.getLastLoginIp());
        assertEquals("Fixture region", result.getLastLoginIpRegion());
        assertEquals("previous-client", result.getLastLoginUserAgent());
        assertEquals(last.getCreateTime(), result.getLastLoginTime());
        assertTrue(result.getNeedUpdatePwdFlag());
        assertEquals(List.of(item), result.getMenuList());

        profile.setAvatar(null);
        profile.setActualName("Renamed employee");
        var refreshed = controller.getLoginInfo(authenticatedRefresh()).getData();
        assertEquals("Renamed employee", refreshed.getUserName());
        assertNull(refreshed.getAvatar());
        assertEquals("Renamed team", refreshed.getDepartmentName());
        assertTrue(refreshed.getMenuList().isEmpty());
        assertNull(refreshed.getLastLoginIp());
        assertNull(refreshed.getLastLoginIpRegion());
        assertNull(refreshed.getLastLoginUserAgent());
        assertNull(refreshed.getLastLoginTime());
        assertFalse(refreshed.getNeedUpdatePwdFlag());
        verify(directory, times(2)).findById(42L);
        verify(directory, times(2)).departmentName(7L);
        verify(access, times(2)).withMenus(profile);
        verify(logs, times(2)).queryLastByUserId(42L, UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS);
        verify(passwords, times(2)).checkNeedChangePassword(UserTypeEnum.ADMIN_EMPLOYEE.getValue(), 42L);
        verifyNoMoreInteractions(directory, access, logs, passwords);
        verifyNoInteractions(sessions);
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "disabled", "deleted", "unknownDisabled", "unknownDeleted", "wrongEmployee"})
    void unavailableAccountsCannotRefreshOrReadDetails(String state) {
        var profile = new EmployeeProfile();
        profile.setEmployeeId(state.equals("wrongEmployee") ? 43L : 42L);
        profile.setDisabledFlag(state.equals("unknownDisabled") ? null : state.equals("disabled"));
        profile.setDeletedFlag(state.equals("unknownDeleted") ? null : state.equals("deleted"));
        var request = request();
        new LoginProfile(user, state.equals("missing") ? null : profile, List.of()).attach(request);
        var result = controller.getLoginInfo(request);
        assertEquals(30007, result.getCode());
        assertNull(result.getData());
        verify(directory, never()).departmentName(any());
        verifyNoInteractions(access, logs, passwords, sessions);
    }

    @Test
    void missingOrDifferentRequestIdentityCannotReuseAProfileEvenForTheSameEmployee() {
        var profile = new EmployeeProfile();
        profile.setEmployeeId(42L);
        profile.setDisabledFlag(false);
        profile.setDeletedFlag(false);
        var request = request();
        assertEquals(30007, controller.getLoginInfo(request).getCode());
        var previous = new StaffPrincipal(42L, "Synthetic", null, false, null, null);
        new LoginProfile(previous, profile, List.of()).attach(request);
        assertEquals(30007, controller.getLoginInfo(request).getCode());
        assertNull(LoginProfile.take(request));
        verifyNoInteractions(directory, access, logs, passwords, sessions);
    }

    @Test
    void logoutRevokesOnlyCurrentTokenAndAuditsThePrincipal() {
        try (var regions = mockStatic(IpAddressUtils.class)) {
            assertTrue(controller.logout(request()).getOk());
            regions.verify(() -> IpAddressUtils.getRegion("192.0.2.1"));
        }
        verify(sessions).logout(token);
        verifyNoMoreInteractions(sessions);
        verify(logs).log(argThat(log -> log.getUserId().equals(42L) && log.getUserName().equals("Synthetic")
                && log.getLoginResult().equals(LoginLogResultEnum.LOGIN_OUT.getValue())));
    }

    @Test
    void missingUserOrCredentialCannotRefreshOrLogout() {
        assertEquals(30007, service.getLoginInfo(null, token, null).getCode());
        assertEquals(30007, service.getLoginInfo(user, null, null).getCode());
        assertEquals(30007, service.logout(null, token).getCode());
        assertEquals(30007, service.logout(user, null).getCode());
        verifyNoInteractions(directory, access, logs, passwords, sessions);
    }
}
