package org.openats.infrastructure.security;

import io.swagger.v3.oas.models.Operation;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.platform.commons.support.ReflectionSupport;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.infrastructure.web.ApiOperationCustomizer;
import org.openats.modules.application.service.ApplicationService;
import org.openats.modules.application.service.ApplicationActionService;
import org.openats.modules.application.service.ApplicationCaseService;
import org.openats.modules.application.service.FlowService;
import org.openats.modules.interview.service.InterviewService;
import org.openats.modules.offer.service.OfferActionService;
import org.openats.modules.offer.service.OfferService;
import org.openats.modules.audit.operation.service.OperateLogService;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.login.service.LoginService;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.file.service.FileService;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.opening.service.JdService;
import org.openats.modules.opening.service.OpeningService;
import org.openats.modules.opening.service.SeatService;
import org.openats.modules.opening.service.ClosureService;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.organization.department.service.DepartmentService;
import org.openats.modules.organization.employee.service.EmployeeService;
import org.openats.modules.organization.position.service.PositionService;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.menu.service.MenuService;
import org.openats.modules.permission.role.service.RoleDataScopeService;
import org.openats.modules.permission.role.service.RoleEmployeeService;
import org.openats.modules.permission.role.service.RoleMenuService;
import org.openats.modules.permission.role.service.RoleService;
import org.openats.modules.permission.scope.service.DataScopeService;
import org.openats.modules.recruiting.service.RecruitingService;
import org.openats.modules.system.api.SecurityPolicy;
import org.openats.modules.system.config.service.ConfigService;
import org.openats.modules.system.dictionary.service.DictionaryService;
import org.openats.modules.system.health.service.HeartbeatService;
import org.openats.modules.system.table.service.TableColumnService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.ClassUtils;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(AuthorizationMvc.class)
@MockitoBean(types = {
        OperateLogService.class, CaptchaService.class, LoginLogService.class, LoginService.class,
        LoginAttemptService.class, FileService.class, MessageService.class, DepartmentService.class,
        EmployeeService.class, PositionService.class, MenuService.class, RoleDataScopeService.class,
        RoleEmployeeService.class, RoleMenuService.class, RoleService.class, DataScopeService.class,
        SecurityPolicy.class, ConfigService.class, DictionaryService.class, HeartbeatService.class,
        TableColumnService.class, RecruitingService.class, org.openats.modules.recruiting.service.TransferService.class, OpeningService.class, org.openats.modules.opening.service.TeamService.class, SeatService.class, ClosureService.class, JdService.class,
        org.openats.modules.application.service.ApplicationBoardService.class,
        org.openats.modules.application.service.ApplicationMoveService.class,
        org.openats.modules.opening.service.PublicationService.class, ApplicationService.class, org.openats.modules.application.service.PortalService.class,
        org.openats.modules.application.service.AccountService.class, org.openats.modules.application.service.IntakeService.class, org.openats.modules.application.service.GuestService.class, org.openats.modules.application.service.ScreenService.class,
        org.openats.modules.application.service.TalentService.class, org.openats.modules.application.service.ReferralService.class,
        org.openats.modules.application.service.ReportService.class,
        ApplicationActionService.class, ApplicationCaseService.class, FlowService.class, org.openats.modules.application.service.BrandService.class,
        org.openats.modules.application.service.FormService.class,
        org.openats.modules.application.service.ContactReviewService.class,
        org.openats.modules.application.service.PrivacyService.class,
        org.openats.modules.application.service.FlowMigrationService.class,
        org.openats.modules.workbench.service.WorkbenchService.class,
        org.openats.modules.workbench.service.ReminderService.class,
        org.openats.modules.interview.service.InvitationService.class,
        InterviewService.class, OfferService.class, OfferActionService.class, org.openats.modules.offer.service.OfferCatalog.class, org.openats.modules.offer.service.OfferReviewService.class, org.openats.modules.offer.service.OfferLifecycleService.class, org.openats.modules.offer.service.JoiningService.class, org.openats.modules.offer.service.HandoffService.class
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ManagementAccessTest {
    private static final String TOKEN = "a".repeat(64);
    @MockitoBean StaffSessions sessions;
    @MockitoBean EmployeeDirectory directory;
    @MockitoBean EmployeeAccess access;

    private final Map<String, HandlerMethod> handlers = new LinkedHashMap<>();
    private Map<String, ApiAuthorization> matrix;
    private Set<String> actions;
    private MockMvc mvc;

    @BeforeAll
    void setup(@Autowired WebApplicationContext context, @Autowired RequestMappingHandlerMapping mapping)
            throws IOException {
        mvc = AuthorizationMvc.build(context);
        matrix = ApiAuthorization.readMatrix();
        actions = matrix.values().stream().filter(ApiAuthorization::isAction)
                .map(ApiAuthorization::rule).collect(Collectors.toCollection(HashSet::new));
        actions.add("system:employee:role:query"); // Employee role fields have a separate grant.
        mapping.getHandlerMethods().forEach((info, handler) -> {
            var methods = info.getMethodsCondition().getMethods();
            assertFalse(methods.isEmpty(), () -> "Explicit HTTP method required for " + handler);
            for (var method : methods) {
                for (var path : info.getPatternValues()) {
                    String route = method + " " + path;
                    assertNull(handlers.putIfAbsent(route, handler), () -> "Ambiguous matrix key: " + route);
                }
            }
        });
    }

    @Test
    void matrixCoversAllAndOnlyApplicationMappings() throws java.io.IOException {
        assertThat(handlers.keySet()).containsExactlyInAnyOrderElementsOf(matrix.keySet());
        var expected = new java.util.Properties();
        try (var input = new org.springframework.core.io.ClassPathResource("security/contract.properties").getInputStream()) {
            expected.load(input);
        }
        assertEquals(Integer.parseInt(expected.getProperty("routes")), matrix.size());
        assertEquals(Integer.parseInt(expected.getProperty("actions")), actions.size());
    }

    @Test
    void documentationMatchesEveryAccessRule() {
        var customizer = new ApiOperationCustomizer();
        for (var endpoint : matrix.values()) {
            Operation operation = customizer.customize(new Operation(), handlers.get(endpoint.route()));
            if (endpoint.rule().equals("PUBLIC")) {
                assertThat(operation.getSecurity()).as(endpoint.route()).isEmpty();
            } else {
                assertThat(operation.getSecurity()).as(endpoint.route()).isNull();
            }
            String note = String.valueOf(operation.getDescription());
            assertEquals(endpoint.rule().equals("ADMIN"), note.contains("仅管理员"), endpoint.route());
            assertEquals(endpoint.isAction(), note.contains("访问条件"), endpoint.route());
            if (endpoint.isAction()) assertThat(note).as(endpoint.route()).contains(endpoint.rule());
        }
    }

    @Test
    void additionalEvidenceNamesEnabledTests() {
        var classes = ReflectionSupport.findAllClassesInPackage("org.openats",
                type -> type != ManagementAccessTest.class && !Modifier.isAbstract(type.getModifiers())
                        && !type.isAnnotationPresent(Disabled.class),
                name -> name.endsWith("Test"));
        var references = classes.stream().flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
                .filter(method -> method.isAnnotationPresent(Test.class) || method.isAnnotationPresent(ParameterizedTest.class))
                .filter(method -> !method.isAnnotationPresent(Disabled.class) && method.getReturnType() == void.class
                        && !Modifier.isPrivate(method.getModifiers()) && !Modifier.isStatic(method.getModifiers()))
                .collect(Collectors.groupingBy(method -> method.getDeclaringClass().getSimpleName() + "#" + method.getName()));

        for (var endpoint : matrix.values()) {
            assertThat(endpoint.tests()).as(endpoint.route()).isNotEmpty().doesNotHaveDuplicates();
            if (endpoint.coverage().equals("数据库")) {
                assertThat(endpoint.tests()).as(endpoint.route()).anyMatch(test -> test.contains("PostgresTest#"));
            }
            for (String test : endpoint.tests()) {
                assertThat(references.get(test)).as("%s → %s", endpoint.route(), test).hasSize(1);
            }
        }
    }

    Collection<ApiAuthorization> endpoints() {
        return matrix.values();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    void enforceEndpointContract(ApiAuthorization endpoint) throws Exception {
        var handler = handlers.get(endpoint.route());
        assertNotNull(handler, endpoint::route);
        verifyDeclaration(endpoint, handler);
        if (endpoint.rule().equals("PUBLIC")) {
            expect(endpoint, null, 0, "anonymous");
            expect(endpoint, "stale", 0, "public with stale credential");
            verifyNoInteractions(sessions, directory, access);
            return;
        }

        when(sessions.authenticate(TOKEN)).thenReturn(42L);
        when(sessions.authenticate("stale")).thenThrow(new BadCredentialsException("fixture"));
        expect(endpoint, null, 30007, "anonymous");
        expect(endpoint, "stale", 30007, "invalid session");
        verifyNoInteractions(directory, access);

        var staff = new EmployeeProfile();
        staff.setEmployeeId(42L);
        staff.setDisabledFlag(false);
        staff.setDeletedFlag(false);
        staff.setAdministratorFlag(false);
        when(directory.findById(42L)).thenReturn(staff);
        grants(Set.of(), Set.of());
        expect(endpoint, TOKEN, endpoint.rule().equals("STAFF") ? 0 : 30005, "ordinary staff");

        if (endpoint.isAction()) {
            String action = endpoint.rule();
            var others = new HashSet<>(actions);
            others.remove(action);
            grants(Set.of(), others);
            expect(endpoint, TOKEN, 30005, "all other actions");
            grants(Set.of(action), Set.of());
            expect(endpoint, TOKEN, 30005, "role name only");
            grants(Set.of(), Set.of(action.substring(0, action.lastIndexOf(':')) + ":*"));
            expect(endpoint, TOKEN, 0, "matching grant pattern");
            grants(Set.of(), Set.of(action));
            expect(endpoint, TOKEN, 0, "exact action");
            grants(Set.of(), Set.of());
            expect(endpoint, TOKEN, 30005, "revoked on same session");
        } else if (endpoint.rule().equals("ADMIN")) {
            grants(Set.of("admin"), Set.of("*"));
            expect(endpoint, TOKEN, 30005, "role and wildcard without administrator flag");
        }
        staff.setAdministratorFlag(true);
        grants(Set.of(), Set.of());
        expect(endpoint, TOKEN, 0, "administrator without actions");
        staff.setAdministratorFlag(false);
        if (!endpoint.rule().equals("STAFF")) {
            expect(endpoint, TOKEN, 30005, "administrator flag revoked on same session");
        }
        staff.setDisabledFlag(true);
        expect(endpoint, TOKEN, 30008, "disabled account");
        verify(sessions).logout(TOKEN);
    }

    private static void verifyDeclaration(ApiAuthorization endpoint, HandlerMethod handler) {
        var type = handler.getBeanType();
        var method = handler.getMethod();
        String name = type.getSimpleName() + "." + method.getName();
        if (ClassUtils.getMethodCountForName(type, method.getName()) > 1) {
            name += Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                    .collect(Collectors.joining(",", "(", ")"));
        }
        assertEquals(endpoint.handler(), name, endpoint::route);
        assertEquals(endpoint.rule().equals("PUBLIC"), handler.hasMethodAnnotation(NoNeedLogin.class),
                endpoint.route() + " @NoNeedLogin");
        assertEquals(endpoint.rule().equals("ADMIN"), handler.hasMethodAnnotation(AdministratorOnly.class)
                || AnnotatedElementUtils.hasAnnotation(type, AdministratorOnly.class),
                endpoint.route() + " @AdministratorOnly");
        var rule = handler.getMethodAnnotation(PreAuthorize.class);
        if (rule == null) rule = AnnotatedElementUtils.findMergedAnnotation(type, PreAuthorize.class);
        String expected = endpoint.isAction() ? "@permission.has('" + endpoint.rule() + "')" : null;
        assertEquals(expected, rule == null ? null : rule.value(), endpoint.route() + " @PreAuthorize");
    }

    private void grants(Set<String> roles, Set<String> permissions) {
        var grants = new EmployeeAccess.Grants(roles, List.of(), permissions);
        when(access.authorities(any(EmployeeProfile.class))).thenReturn(grants);
        when(access.withMenus(any(EmployeeProfile.class))).thenReturn(grants);
    }

    private void expect(ApiAuthorization endpoint, String token, int code, String actor) throws Exception {
        String uri = endpoint.path().replace("{*path}", "fixture/example.txt").replaceAll("\\{[^}]+}", "42");
        var request = request(HttpMethod.valueOf(endpoint.method()), uri);
        if (token != null) request.header("Authorization", "Bearer " + token);
        String label = endpoint.route() + " / " + actor;
        var result = mvc.perform(request).andExpect(status().isOk());
        var reached = result.andReturn().getRequest().getAttribute(AuthorizationMvc.REACHED);
        if (code == 0) {
            assertEquals(handlers.get(endpoint.route()).getMethod(), reached, label);
            // The boundary returns null. A denial envelope also has HTTP status 200.
            result.andExpect(content().string(""));
        } else {
            assertNull(reached, label);
            result.andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.data").doesNotExist());
        }

        assertNull(SecurityContextHolder.getContext().getAuthentication(), label);
    }
}
