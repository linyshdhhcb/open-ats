package org.openats.infrastructure.security;

import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.config.CorsFilterConfig;
import org.openats.infrastructure.handler.GlobalExceptionHandler;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(StaffSecurityWebTest.Setup.class)
@TestPropertySource(properties = {"spring.profiles.active=test", "access-control-allow-origin=http://localhost:8081"})
class StaffSecurityWebTest {
    @EnableWebMvc
    @Import({StaffAuthenticationConfiguration.class, CorsFilterConfig.class, GlobalExceptionHandler.class,
            Routes.class, AdminRoutes.class})
    static class Setup {
        @Bean
        ThreadPoolTaskExecutor mvcWorker() {
            var worker = new ThreadPoolTaskExecutor();
            worker.setCorePoolSize(1);
            worker.setMaxPoolSize(1);
            worker.setThreadNamePrefix("staff-mvc-test-");
            return worker;
        }

        @Bean
        WebMvcConfigurer asyncConfigurer(ThreadPoolTaskExecutor mvcWorker) {
            return new WebMvcConfigurer() {
                @Override
                public void configureAsyncSupport(AsyncSupportConfigurer config) {
                    config.setTaskExecutor(mvcWorker);
                }
            };
        }
    }

    @RestController
    static class Routes {
        @Autowired CurrentStaff identity;
        @Autowired PermissionChecker permission;

        @GetMapping({"/login/getCaptcha", "/login/getTwoFactorLoginFlag", "/login/sendEmailCode/{name}"})
        public ApiResponse<?> publicGet() {
            assertNull(identity.currentStaff());
            return ApiResponse.ok(identity.currentStaffId());
        }

        @PostMapping("/login")
        public ApiResponse<?> login() {
            return ApiResponse.ok();
        }

        @GetMapping("/login/getLoginInfo")
        public ApiResponse<?> profile() {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            assertNull(auth.getCredentials());
            assertSame(auth.getPrincipal(), identity.currentStaff());
            return ApiResponse.ok(identity.currentStaffId());
        }

        @PostMapping("/fixture/edit")
        @PreAuthorize("@permission.has('system:employee:update')")
        public ApiResponse<?> edit() {
            return ApiResponse.ok();
        }

        @GetMapping("/fixture/admin")
        @AdministratorOnly
        public ApiResponse<?> admin() {
            return ApiResponse.ok();
        }

        @GetMapping("/fixture/async")
        public Callable<ApiResponse<?>> async() {
            var principal = identity.currentStaff();
            return () -> {
                assertSame(principal, identity.currentStaff());
                return ApiResponse.ok(Map.of("id", identity.currentStaffId(),
                        "canEdit", permission.has("system:employee:update"), "thread", Thread.currentThread().getName()));
            };
        }

        @GetMapping("/fixture/async-failure")
        public Callable<ApiResponse<?>> asyncFailure() {
            var principal = identity.currentStaff();
            return () -> {
                assertNotNull(principal);
                assertSame(principal, identity.currentStaff());
                throw new IllegalStateException("fixture");
            };
        }

        @GetMapping("/fixture/failure")
        public void failure() {
            throw new IllegalStateException("fixture");
        }
    }

    @AdministratorOnly
    @RestController
    static class AdminRoutes {
        @GetMapping("/fixture/admin/class")
        public ApiResponse<?> audit() {
            return ApiResponse.ok();
        }
    }

    @MockitoBean StaffSessions sessions;
    @MockitoBean EmployeeDirectory directory;
    @MockitoBean EmployeeAccess access;
    @Autowired ThreadPoolTaskExecutor mvcWorker;
    private static final String TOKEN = "a".repeat(64);
    private static final String ME = "/login/getLoginInfo";
    private static final String AUTH = "Authorization";
    private MockMvc mvc;
    private EmployeeProfile employee;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        employee = new EmployeeProfile();
        employee.setEmployeeId(7L);
        employee.setAdministratorFlag(false);
        employee.setDeletedFlag(false);
        employee.setDisabledFlag(false);
        when(directory.findById(7L)).thenReturn(employee);
        when(access.authorities(employee)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        when(access.withMenus(employee)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        when(sessions.authenticate(TOKEN)).thenReturn(7L);
    }

    @AfterEach
    void contextsCleared() {
        try {
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void expect(MockHttpServletRequestBuilder request, int code) throws Exception {
        var result = mvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andReturn();
        assertNull(result.getRequest().getSession(false));
        assertFalse(result.getResponse().getContentAsString().contains(TOKEN));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void publicPathsAreMethodSpecificAndOldTokensCannotBlockRelogin() throws Exception {
        expect(post("/login").header(AUTH, "Bearer stale"), 0);
        expect(get("/login/getCaptcha"), 0);
        expect(get("/login/getTwoFactorLoginFlag"), 0);
        expect(get("/login/sendEmailCode/example"), 0);
        expect(get("/login"), 30007);
        expect(post("/login/getCaptcha"), 30007);
        expect(get("/login/sendEmailCode/example/extra"), 30007);
        expect(get("/login/logout"), 30007);
        expect(get("/unmapped"), 30007);
        verifyNoInteractions(sessions, directory, access);
    }

    @Test
    void onlyOneBearerHeaderIsAccepted() throws Exception {
        expect(get(ME).cookie(new Cookie(AUTH, TOKEN)).param(AUTH, TOKEN), 30007);
        expect(get(ME).header(AUTH, "Basic " + TOKEN), 30007);
        expect(get(ME).header(AUTH, "Bearer "), 30007);
        expect(get(ME).header(AUTH, "Bearer " + TOKEN, "Bearer " + TOKEN), 30007);
        expect(get(ME).header(AUTH, "Bearer " + TOKEN + ",Bearer " + TOKEN), 30007);
        verifyNoInteractions(sessions);
        mvc.perform(get(ME).header(AUTH, "Bearer " + TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(7));
        expect(get(ME), 30007);
        verify(sessions).authenticate(TOKEN);
    }

    @Test
    void permissionsAreReevaluatedAndAdminRulesApplyToMethodsAndClasses() throws Exception {
        var grants = new EmployeeAccess.Grants(Set.of(), List.of(), Set.of("system:employee:update"));
        when(access.authorities(employee)).thenReturn(grants).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        expect(post("/fixture/edit").header(AUTH, "Bearer " + TOKEN), 0);
        expect(post("/fixture/edit").header(AUTH, "Bearer " + TOKEN), 30005);
        expect(get("/fixture/admin").header(AUTH, "Bearer " + TOKEN), 30005);
        expect(get("/fixture/admin/class").header(AUTH, "Bearer " + TOKEN), 30005);
        employee.setAdministratorFlag(true);
        expect(get("/fixture/admin").header(AUTH, "Bearer " + TOKEN), 0);
        expect(get("/fixture/admin/class").header(AUTH, "Bearer " + TOKEN), 0);
        expect(post("/fixture/edit").header(AUTH, "Bearer " + TOKEN), 0);
    }

    @Test
    void failedAuthenticationIsClosedAndNeverEchoesTheCause() throws Exception {
        when(sessions.authenticate(TOKEN))
                .thenThrow(new BadCredentialsException(TOKEN))
                .thenThrow(new CredentialsExpiredException(TOKEN))
                .thenThrow(new IllegalStateException(TOKEN));
        expect(get(ME).header(AUTH, "Bearer " + TOKEN), 30007);
        expect(get(ME).header(AUTH, "Bearer " + TOKEN), 30012);
        expect(get(ME).header(AUTH, "Bearer " + TOKEN), 10001);
        verifyNoInteractions(directory, access);
    }

    @Test
    void disabledAccountCannotReuseAnExistingSession() throws Exception {
        employee.setDisabledFlag(true);
        expect(get(ME).header(AUTH, "Bearer " + TOKEN), 30008);
        verify(sessions).logout(TOKEN);
        verifyNoInteractions(access);
    }

    @Test
    void corsPreflightUsesConfiguredOriginOnly() throws Exception {
        mvc.perform(options(ME).header("Origin", "http://localhost:8081")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", AUTH))
                .andExpect(status().is2xxSuccessful())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8081"));
        mvc.perform(options(ME).header("Origin", "https://example.invalid")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(sessions);
    }

    @Test
    void businessErrorsDoNotLeakRequestState() throws Exception {
        expect(get("/fixture/failure").header(AUTH, "Bearer " + TOKEN), 10001);
        expect(get(ME), 30007);
    }

    @Test
    void unhandledServletFailurePropagatesAfterContextCleanup(@Autowired WebApplicationContext context) {
        var request = new MockHttpServletRequest("GET", "/fixture/downstream");
        request.setServletPath("/fixture/downstream");
        request.addHeader(AUTH, "Bearer " + TOKEN);
        var filters = context.getBean("springSecurityFilterChain", Filter.class);
        var cause = new IOException("fixture");
        var thrown = assertThrows(IOException.class, () -> filters.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> {
                    assertEquals(7L, context.getBean(CurrentStaff.class).currentStaffId());
                    throw cause;
                }));
        assertSame(cause, thrown);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void previousThreadIdentityIsIgnoredOnPublicAndMissingTokenRequests() throws Exception {
        StaffTestIdentity.login(31, true, null);
        expect(get("/login/getCaptcha"), 0);
        StaffTestIdentity.login(31, true, null);
        expect(get(ME), 30007);
        verifyNoInteractions(sessions, directory, access);
    }

    @Test
    void reusedAsyncWorkerIsolatesIdentitiesAndPermissions() throws Exception {
        var reader = new EmployeeProfile();
        reader.setEmployeeId(8L);
        reader.setAdministratorFlag(false);
        reader.setDeletedFlag(false);
        reader.setDisabledFlag(false);
        String second = "b".repeat(64);
        when(sessions.authenticate(second)).thenReturn(8L);
        when(directory.findById(8L)).thenReturn(reader);
        when(access.authorities(employee)).thenReturn(
                new EmployeeAccess.Grants(Set.of(), List.of(), Set.of("system:employee:update")));
        when(access.authorities(reader)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));

        String worker = cleanWorker();
        assertNotEquals(Thread.currentThread().getName(), worker);
        checkAsync(TOKEN, 7, true, worker);
        checkAsync(second, 8, false, worker);
        verify(sessions, times(2)).authenticate(TOKEN);
        verify(sessions, times(2)).authenticate(second);
    }

    private void checkAsync(String token, int id, boolean canEdit, String worker) throws Exception {
        var result = mvc.perform(get("/fixture/async").header(AUTH, "Bearer " + token))
                .andExpect(request().asyncStarted()).andReturn();
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        mvc.perform(asyncDispatch(result)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id)).andExpect(jsonPath("$.data.canEdit").value(canEdit))
                .andExpect(jsonPath("$.data.thread").value(worker));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(worker, cleanWorker());
    }

    // Submit directly to the same executor, outside MVC's per-Callable security interceptor.
    private String cleanWorker() throws Exception {
        return mvcWorker.submit(() -> {
            assertNull(SecurityContextHolder.getContext().getAuthentication());
            return Thread.currentThread().getName();
        }).get(5, TimeUnit.SECONDS);
    }

    @Test
    void asyncFailureClearsTheWorkerAndBothDispatches() throws Exception {
        String worker = cleanWorker();
        var result = mvc.perform(get("/fixture/async-failure").header(AUTH, "Bearer " + TOKEN))
                .andExpect(request().asyncStarted()).andReturn();
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertInstanceOf(IllegalStateException.class, result.getAsyncResult(5000));
        assertEquals(worker, cleanWorker());
        mvc.perform(asyncDispatch(result)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(10001));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        expect(get(ME), 30007);
    }

    @Test
    void revokedSessionCannotReturnTheCompletedAsyncResult() throws Exception {
        when(sessions.authenticate(TOKEN)).thenReturn(7L).thenThrow(new BadCredentialsException("expired"));
        var result = mvc.perform(get("/fixture/async").header(AUTH, "Bearer " + TOKEN))
                .andExpect(request().asyncStarted()).andReturn();
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertInstanceOf(ApiResponse.class, result.getAsyncResult(5000));
        mvc.perform(asyncDispatch(result)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(30007)).andExpect(jsonPath("$.data").doesNotExist());
        verify(sessions, times(2)).authenticate(TOKEN);
        cleanWorker();
    }
}
