package org.openats.modules.auth.login.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.common.enums.SystemEnvironmentEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.SystemEnvironment;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.IpAddressUtils;
import org.openats.infrastructure.config.DataSourceConfig;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.encryption.service.ApiEncryptService;
import org.openats.infrastructure.security.session.IsolatedRedis;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.login.service.LoginResultAssembler;
import org.openats.modules.auth.login.service.LoginService;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.auth.security.service.PasswordService;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LoginFlowTest {
    private static final String AVATAR_KEY = "private/common/fixture.png";

    @EnableWebMvc
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({StaffAuthenticationConfiguration.class, LoginController.class, LoginService.class, LoginResultAssembler.class})
    static class Setup {}

    private static JsonNode assertProfile(MvcResult result) throws Exception {
        var response = new ObjectMapper().readTree(result.getResponse().getContentAsByteArray());
        var data = response.path("data");
        assertEquals(7, data.path("employeeId").asInt());
        assertEquals(data.path("employeeId"), data.path("userId"));
        assertEquals("Fixture employee", data.path("actualName").asText());
        assertEquals(data.path("actualName"), data.path("userName"));
        assertTrue(data.hasNonNull("userType"));
        assertEquals("Fixture team", data.path("departmentName").asText());
        assertEquals("/support/file/avatar", data.path("avatar").asText());
        assertNull(response.findValue("deletedFlag"));
        assertFalse(response.toString().contains(AVATAR_KEY));
        return data;
    }

    @Test
    void onlyVerifiedLoginsCreateASessionAndLogoutInvalidatesIt(@TempDir Path temp) throws Exception {
        var account = new EmployeeProfile();
        account.setEmployeeId(7L);
        account.setLoginName("fixture");
        account.setActualName("Fixture employee");
        account.setAvatar(AVATAR_KEY);
        account.setDepartmentId(8L);
        account.setDeletedFlag(false);
        account.setDisabledFlag(false);
        account.setAdministratorFlag(false);
        var directory = mock(EmployeeDirectory.class);
        when(directory.findByLoginName("fixture")).thenReturn(account);
        when(directory.findById(7L)).thenReturn(account);
        when(directory.departmentName(8L)).thenReturn("Fixture team");
        var access = mock(EmployeeAccess.class);
        // Both an unavailable employee and an active employee without roles have empty grants.
        when(access.withMenus(nullable(EmployeeProfile.class))).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        var captcha = mock(CaptchaService.class);
        when(captcha.checkCaptcha(any())).thenReturn(ApiResponse.ok());
        var attempts = mock(LoginAttemptService.class);
        when(attempts.checkLogin(7L, UserTypeEnum.ADMIN_EMPLOYEE)).thenReturn(ApiResponse.ok());
        var encryption = mock(ApiEncryptService.class);
        when(encryption.decrypt("fixture-input")).thenReturn("fixture-value");
        var credentials = mock(EmployeeCredentials.class);
        when(credentials.matchesPassword(7L, "fixture-value")).thenReturn(false, true);

        // Use the same service proxy as the application without creating a data source.
        var monitoring = new DataSourceConfig();
        ReflectionTestUtils.setField(monitoring, "methodPointcut", "org.openats..*Service.*");
        try (var redis = IsolatedRedis.start(temp); var regions = mockStatic(IpAddressUtils.class)) {
            new WebApplicationContextRunner()
                    .withUserConfiguration(Setup.class)
                    .withInitializer(ctx -> {
                        var beans = ctx.getBeanFactory();
                        beans.registerSingleton("monitor", monitoring.defaultPointcutAdvisor());
                        beans.registerSingleton("stringRedisTemplate", redis.template());
                        beans.registerSingleton("directory", directory);
                        beans.registerSingleton("access", access);
                        beans.registerSingleton("captchaService", captcha);
                        beans.registerSingleton("loginAttemptService", attempts);
                        beans.registerSingleton("apiEncryptService", encryption);
                        beans.registerSingleton("credentials", credentials);
                        beans.registerSingleton("loginLogService", mock(LoginLogService.class));
                        beans.registerSingleton("protectPasswordService", mock(PasswordService.class));
                        beans.registerSingleton("securityPolicy", mock(SecurityPolicy.class));
                        beans.registerSingleton("loginCodes", mock(LoginCodeSender.class));
                        beans.registerSingleton("redisService", mock(RedisService.class));
                    })
                    .withBean(SystemEnvironment.class, () -> new SystemEnvironment(false, "openats", SystemEnvironmentEnum.TEST))
                    .run(ctx -> {
                        assertTrue(AopUtils.isCglibProxy(ctx.getBean(StaffIdentityLoader.class)));
                        var mvc = MockMvcBuilders.webAppContextSetup(ctx.getSourceApplicationContext())
                                .addFilters(ctx.getBean("springSecurityFilterChain", Filter.class)).build();
                        String body = """
                                {"loginName":"fixture","password":"fixture-input","loginDevice":1,
                                 "captchaCode":"test","captchaUuid":"test"}
                                """;
                        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body))
                                .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.not(0)))
                                .andExpect(jsonPath("$.data.token").doesNotExist());
                        assertTrue(redis.template().keys("*").isEmpty());
                        var result = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn();
                        String token = assertProfile(result).path("token").asText();
                        assertTrue(token.matches("[0-9a-f]{64}"));
                        String header = "bEaReR " + token;
                        verify(directory).findById(7L);
                        verify(access).withMenus(account);
                        clearInvocations(directory, access);
                        // A failed second login on the same device must leave the original session intact.
                        when(directory.findById(7L)).thenReturn(null, account);
                        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(body))
                                .andExpect(jsonPath("$.code").value(30001))
                                .andExpect(jsonPath("$.data").doesNotExist());
                        verify(directory).findById(7L);
                        verifyNoInteractions(access);
                        clearInvocations(directory);
                        // Reject ambiguous credentials before reading a profile or revoking the active session.
                        for (String path : List.of("/login/getLoginInfo", "/login/logout")) {
                            mvc.perform(get(path).header("Authorization", header, header))
                                    .andExpect(jsonPath("$.code").value(30007))
                                    .andExpect(jsonPath("$.data").doesNotExist());
                        }
                        verifyNoInteractions(directory, access);
                        var refresh = mvc.perform(get("/login/getLoginInfo").header("Authorization", header))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn();
                        assertEquals(token, assertProfile(refresh).path("token").asText());
                        assertEquals(AVATAR_KEY, account.getAvatar());
                        verify(directory).findById(7L);
                        verify(access).withMenus(account);
                        verifyNoMoreInteractions(access);
                        clearInvocations(directory, access);
                        when(access.authorities(account)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
                        mvc.perform(get("/login/logout").header("Authorization", header))
                                .andExpect(jsonPath("$.code").value(0));
                        mvc.perform(get("/login/getLoginInfo").header("Authorization", header))
                                .andExpect(jsonPath("$.code").value(30007));
                        verify(directory).findById(7L);
                        verify(access).authorities(account);
                        verifyNoMoreInteractions(access);
                        assertTrue(redis.template().keys("*").isEmpty());

                        assertNull(SecurityContextHolder.getContext().getAuthentication());
                        SecurityContextHolder.clearContext();
                    });
        }
    }
}
