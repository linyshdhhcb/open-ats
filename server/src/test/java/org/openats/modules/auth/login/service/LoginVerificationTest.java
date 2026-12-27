package org.openats.modules.auth.login.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.encryption.service.ApiEncryptService;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.login.dto.LoginDTO;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.auth.security.service.PasswordService;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginVerificationTest {
    @Mock EmployeeDirectory directory;
    @Mock EmployeeCredentials credentials;
    @Mock CaptchaService captchas;
    @Mock LoginLogService logs;
    @Mock LoginAttemptService attempts;
    @Mock EmployeeAccess access;
    @Mock PasswordService passwords;
    @Mock ApiEncryptService encryption;
    @Mock SecurityPolicy policy;
    @Mock LoginCodeSender sender;
    @Mock RedisService redis;
    @Mock StaffSessions sessions;
    private LoginService service;

    private final EmployeeProfile profile = new EmployeeProfile();
    private final LoginDTO input = new LoginDTO();

    @BeforeEach
    void setup() {
        var results = new LoginResultAssembler(directory, access, logs, passwords);
        service = new LoginService(directory, credentials, captchas, logs, results, attempts, encryption,
                policy, sender, redis, sessions);
    }

    private void prepare() {
        profile.setEmployeeId(42L);
        profile.setDeletedFlag(false);
        profile.setDisabledFlag(false);
        profile.setEmail("synthetic@example.invalid");
        input.setLoginDevice(1);
        input.setLoginName("synthetic");
        when(directory.findByLoginName(input.getLoginName())).thenReturn(profile);
        when(policy.isTwoFactorLoginEnabled()).thenReturn(true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"disabled", "deleted", "missing"})
    void unavailableAccountsDoNotRevealStateOrSend(String state) {
        prepare();
        profile.setDeletedFlag(state.equals("deleted"));
        profile.setDisabledFlag(state.equals("disabled"));
        if (state.equals("missing")) when(directory.findByLoginName(input.getLoginName())).thenReturn(null);
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());
        assertTrue(service.sendEmailCode(input.getLoginName()).getOk());
        var result = service.login(input, "", "");
        assertFalse(result.getOk());
        assertEquals("登录名或密码错误！", result.getMsg());
        verifyNoInteractions(sender, redis, credentials, access, sessions);
        verify(directory, never()).departmentName(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void invalidDirectoryIdCannotStartCredentialVerification(Long id) {
        profile.setEmployeeId(id);
        profile.setDeletedFlag(false);
        profile.setDisabledFlag(false);
        input.setLoginDevice(1);
        input.setLoginName("synthetic");
        when(directory.findByLoginName(input.getLoginName())).thenReturn(profile);
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());

        var result = service.login(input, "", "");
        assertEquals(30001, result.getCode());
        assertEquals("登录名或密码错误！", result.getMsg());
        assertNull(result.getData());
        verify(directory, never()).findById(any());
        verifyNoInteractions(encryption, attempts, credentials, redis, access, sessions, logs);
    }

    @Test
    void simultaneousSendsOnlyDeliverOnce() {
        prepare();
        when(redis.generateRedisKey(anyString(), anyString())).thenReturn("test");
        when(redis.getLock("test:send", 60000L)).thenReturn(true, false);
        when(sender.sendLoginCode(eq(profile.getEmail()), matches("[0-9]{4}"))).thenReturn(ApiResponse.ok());
        assertTrue(service.sendEmailCode(input.getLoginName()).getOk());
        assertTrue(service.sendEmailCode(input.getLoginName()).getOk());
        verify(sender).sendLoginCode(eq(profile.getEmail()), anyString());
        verify(redis).set(eq("test"), matches("[0-9]{4}_[0-9]+"), eq(300L));
    }

    @Test
    void failedDeliveryInvalidatesOnlyTheCodeThatFailed() {
        prepare();
        when(redis.generateRedisKey(anyString(), anyString())).thenReturn("test");
        when(redis.getLock("test:send", 60000L)).thenReturn(true);
        when(sender.sendLoginCode(anyString(), anyString())).thenReturn(ApiResponse.userErrorParam());
        assertFalse(service.sendEmailCode(input.getLoginName()).getOk());
        var stored = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(redis).set(eq("test"), stored.capture(), eq(300L));
        verify(redis).consumeIfEqual("test", stored.getValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"expired", "different", "malformed"})
    void failedEmailCheckNeverCreatesSessionOrDeletesCode(String state) {
        prepare();
        input.setEmailCode("1234");
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());
        when(redis.generateRedisKey(anyString(), anyString())).thenReturn("test");
        when(redis.get("test")).thenReturn(switch (state) {
            case "expired" -> null;
            case "different" -> "4321_1000";
            default -> "1234";
        });
        assertFalse(service.login(input, "", "").getOk());
        verifyNoInteractions(credentials, access, sessions);
        verify(directory, never()).departmentName(any());
        verify(redis, never()).consumeIfEqual(anyString(), anyString());
    }

    @Test
    void onlyOneSessionForTwoRequestsObservingTheSameCode() {
        prepare();
        input.setEmailCode("1234");
        when(redis.generateRedisKey(anyString(), anyString())).thenReturn("test");
        when(redis.get("test")).thenReturn("1234_1000");
        when(redis.consumeIfEqual("test", "1234_1000")).thenReturn(true, false);
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());
        when(attempts.checkLogin(42L, UserTypeEnum.ADMIN_EMPLOYEE)).thenReturn(ApiResponse.ok());
        when(encryption.decrypt(input.getPassword())).thenReturn("synthetic");
        when(credentials.matchesPassword(42L, "synthetic")).thenReturn(true);
        profile.setDepartmentId(6L);
        profile.setAdministratorFlag(true);
        profile.setActualName("Former name");
        when(directory.departmentName(anyLong())).thenAnswer(call -> call.getArgument(0).equals(7L) ? "Test team" : "Former team");
        var current = new EmployeeProfile();
        current.setEmployeeId(42L);
        current.setDeletedFlag(false);
        current.setDisabledFlag(false);
        current.setActualName("Current name");
        current.setAdministratorFlag(false);
        current.setDepartmentId(7L);
        current.setAvatar("private/common/test.png");
        when(directory.findById(42L)).thenReturn(current);
        when(access.withMenus(current)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        when(sessions.issue(42L, LoginDeviceEnum.PC)).thenReturn("test-issued-token");
        var first = service.login(input, "", "");
        assertTrue(first.getOk());
        assertEquals("test-issued-token", first.getData().getToken());
        assertFalse(first.toString().contains("test-issued-token"));
        assertEquals(UserTypeEnum.ADMIN_EMPLOYEE, first.getData().getUserType());
        assertEquals("Current name", first.getData().getUserName());
        assertFalse(first.getData().getAdministratorFlag());
        assertTrue(first.getData().getMenuList().isEmpty());
        assertEquals(7L, first.getData().getDepartmentId());
        assertEquals("Test team", first.getData().getDepartmentName());
        assertEquals("/support/file/avatar", first.getData().getAvatar());
        assertEquals("private/common/test.png", current.getAvatar());
        assertNull(first.getData().getIp());
        assertNull(first.getData().getUserAgent());
        assertFalse(service.login(input, "", "").getOk());
        verify(sessions).issue(42L, LoginDeviceEnum.PC);
        verify(redis, never()).delete("test");
        var order = inOrder(credentials, redis, directory, access, logs, passwords, attempts, sessions);
        order.verify(credentials).matchesPassword(42L, "synthetic");
        order.verify(redis).consumeIfEqual("test", "1234_1000");
        order.verify(directory).findById(42L);
        order.verify(access).withMenus(current);
        order.verify(directory).departmentName(7L);
        order.verify(logs).queryLastByUserId(42L, UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS);
        order.verify(passwords).checkNeedChangePassword(UserTypeEnum.ADMIN_EMPLOYEE.getValue(), 42L);
        order.verify(attempts).removeLoginFail(42L, UserTypeEnum.ADMIN_EMPLOYEE);
        order.verify(sessions).issue(42L, LoginDeviceEnum.PC);
        order.verify(logs).log(argThat(event -> event.getUserId().equals(42L)
                && "Current name".equals(event.getUserName())
                && LoginLogResultEnum.LOGIN_SUCCESS.getValue().equals(event.getLoginResult())
                && LoginDeviceEnum.PC.getDesc().equals(event.getLoginDevice())));
        verify(directory, times(2)).findByLoginName(input.getLoginName());
        verifyNoMoreInteractions(directory, access);
    }

    private void prepareVerifiedPassword() {
        prepare();
        when(policy.isTwoFactorLoginEnabled()).thenReturn(false);
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());
        when(attempts.checkLogin(42L, UserTypeEnum.ADMIN_EMPLOYEE)).thenReturn(ApiResponse.ok());
        when(encryption.decrypt(input.getPassword())).thenReturn("synthetic");
        when(credentials.matchesPassword(42L, "synthetic")).thenReturn(true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "wrongEmployee", "missingId", "disabled", "deleted", "unknownDisabled", "unknownDeleted"})
    void unavailableAfterVerificationCannotReplaceASessionOrClearFailures(String state) {
        prepareVerifiedPassword();
        var current = new EmployeeProfile();
        current.setEmployeeId(state.equals("wrongEmployee") ? 43L : 42L);
        if (state.equals("missingId")) current.setEmployeeId(null);
        current.setDisabledFlag(state.equals("unknownDisabled") ? null : state.equals("disabled"));
        current.setDeletedFlag(state.equals("unknownDeleted") ? null : state.equals("deleted"));
        when(directory.findById(42L)).thenReturn(state.equals("missing") ? null : current);

        var result = service.login(input, "", "");
        assertFalse(result.getOk());
        assertEquals(30001, result.getCode());
        assertEquals("登录名或密码错误！", result.getMsg());
        assertNull(result.getData());
        var order = inOrder(credentials, directory);
        order.verify(credentials).matchesPassword(42L, "synthetic");
        order.verify(directory).findById(42L);
        verify(directory, never()).departmentName(any());
        verify(attempts).checkLogin(42L, UserTypeEnum.ADMIN_EMPLOYEE);
        verify(logs).log(argThat(event -> Long.valueOf(42L).equals(event.getUserId())
                && LoginLogResultEnum.LOGIN_FAIL.getValue().equals(event.getLoginResult())));
        verifyNoMoreInteractions(attempts, logs);
        verifyNoInteractions(access, passwords, sessions);
    }

    @ParameterizedTest
    @ValueSource(strings = {"account", "menus", "department", "history", "passwordPolicy"})
    void failedProfileLookupCannotIssueOrReplaceASession(String stage) {
        prepareVerifiedPassword();
        var failure = new IllegalStateException("Fixture unavailable");
        if (!stage.equals("account")) {
            when(directory.findById(42L)).thenReturn(profile);
            if (!stage.equals("menus")) {
                when(access.withMenus(profile)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
            }
        }
        switch (stage) {
            case "account" -> when(directory.findById(42L)).thenThrow(failure);
            case "menus" -> when(access.withMenus(profile)).thenThrow(failure);
            case "department" -> when(directory.departmentName(profile.getDepartmentId())).thenThrow(failure);
            case "history" -> when(logs.queryLastByUserId(42L, UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS))
                    .thenThrow(failure);
            case "passwordPolicy" -> when(passwords.checkNeedChangePassword(UserTypeEnum.ADMIN_EMPLOYEE.getValue(), 42L))
                    .thenThrow(failure);
        }

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.login(input, "", "")));
        verify(attempts, never()).removeLoginFail(any(), any());
        verifyNoInteractions(sessions);
        verify(logs, never()).log(any());
    }

    @Test
    void incorrectPasswordNeitherConsumesTheEmailCodeNorCreatesASession() {
        prepare();
        input.setEmailCode("1234");
        when(captchas.checkCaptcha(input)).thenReturn(ApiResponse.ok());
        when(redis.generateRedisKey(anyString(), anyString())).thenReturn("test");
        when(redis.get("test")).thenReturn("1234_1000");
        when(attempts.checkLogin(42L, UserTypeEnum.ADMIN_EMPLOYEE)).thenReturn(ApiResponse.ok());
        when(encryption.decrypt(input.getPassword())).thenReturn("synthetic");
        when(credentials.matchesPassword(42L, "synthetic")).thenReturn(false);
        assertFalse(service.login(input, "", "").getOk());
        verify(attempts).recordLoginFail(42L, UserTypeEnum.ADMIN_EMPLOYEE, profile.getLoginName(), null);
        verifyNoInteractions(access, sessions);
        verify(directory, never()).departmentName(any());
        verify(redis, never()).consumeIfEqual(anyString(), anyString());
    }
}
