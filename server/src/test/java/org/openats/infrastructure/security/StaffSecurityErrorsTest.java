package org.openats.infrastructure.security;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.exception.BusinessException;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.handler.StaffSecurityErrors;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig({StaffSecurityWebTest.Setup.class, StaffSecurityErrorsTest.Endpoints.class})
@TestPropertySource(properties = {"spring.profiles.active=test", "access-control-allow-origin=http://localhost:8081"})
class StaffSecurityErrorsTest {
    private static final String TOKEN = "d".repeat(64);
    private static final String PRIVATE = "fixture-internal-detail";
    private static final String READ = "/fixture/read";
    private static final byte[] FILE = {0, 1, -1, 42};

    interface ReadService {
        String read();
    }

    @RestController
    static class Endpoints {
        @Autowired ReadService service;

        @GetMapping(READ)
        public ApiResponse<String> read() {
            return ApiResponse.ok(service.read());
        }

        @GetMapping("/fixture/committed")
        public void committed(HttpServletResponse response) throws IOException {
            writeFile(response);
            service.read();
        }
    }

    @MockitoBean StaffSessions sessions;
    @MockitoBean EmployeeDirectory directory;
    @MockitoBean EmployeeAccess access;
    @MockitoBean ReadService service;
    @Autowired StaffSecurityErrors errors;
    private MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        var staff = new EmployeeProfile();
        staff.setEmployeeId(42L);
        staff.setAdministratorFlag(false);
        staff.setDisabledFlag(false);
        staff.setDeletedFlag(false);
        when(sessions.authenticate(TOKEN)).thenReturn(42L);
        when(directory.findById(42L)).thenReturn(staff);
        when(access.authorities(staff)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
    }

    @AfterEach
    void noIdentityOutsideTheRequest() {
        try {
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    static Stream<Arguments> authenticationFailures() {
        return Stream.of(
                Arguments.of(new BadCredentialsException(PRIVATE), 30007),
                Arguments.of(new DisabledException(PRIVATE), 30008),
                Arguments.of(new CredentialsExpiredException(PRIVATE), 30012),
                Arguments.of(new AuthenticationServiceException(PRIVATE), 10001));
    }

    @ParameterizedTest
    @MethodSource("authenticationFailures")
    void authenticationFailuresHaveTheSameContractBeforeAndInsideMvc(AuthenticationException failure, int code)
            throws Exception {
        when(sessions.authenticate(TOKEN)).thenThrow(failure).thenReturn(42L);
        var fromFilter = expectFailure(code);
        verifyNoInteractions(directory, access, service);

        when(service.read()).thenThrow(failure);
        var fromMvc = expectFailure(code);
        verify(service).read();
        assertEquals(fromFilter, fromMvc);
    }

    @Test
    void serviceRefusalAndUnexpectedErrorsStayDistinctAndAllowTheNextRequest() throws Exception {
        when(service.read()).thenThrow(new AccessDeniedException(PRIVATE))
                .thenThrow(new BusinessException(PRIVATE))
                .thenThrow(new IllegalStateException(PRIVATE)).thenReturn("allowed");
        var denied = expectFailure(30005);
        assertEquals(UserErrorCodeEnum.NO_PERMISSION.getMsg(), denied);
        assertEquals(SystemErrorCodeEnum.SYSTEM_ERROR.getMsg(), expectFailure(10001));
        assertEquals(SystemErrorCodeEnum.SYSTEM_ERROR.getMsg(), expectFailure(10001));
        mvc.perform(get(READ).header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value("allowed"));
        verify(service, times(4)).read();

        var response = new MockHttpServletResponse();
        errors.handle(new MockHttpServletRequest(), response, new AccessDeniedException(PRIVATE));
        assertEquals(200, response.getStatus());
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertEquals(Integer.valueOf(30005), JsonPath.<Integer>read(body, "$.code"));
        assertEquals(denied, JsonPath.read(body, "$.msg"));
        assertFalse(body.contains(PRIVATE));
    }

    private String expectFailure(int code) throws Exception {
        var response = mvc.perform(get(READ).header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist("Location")).andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.ok").value(false))
                .andExpect(jsonPath("$.level").value(code == 10001 ? "system" : "user"))
                .andExpect(jsonPath("$.dataType").value(1)).andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.msg").isNotEmpty()).andReturn().getResponse();
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertFalse(body.contains(PRIVATE));
        assertFalse(body.contains(TOKEN));
        return JsonPath.read(body, "$.msg");
    }

    @Test
    void filterHandlersLeaveCommittedDownloadsIntact() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        writeFile(response);
        errors.commence(request, response, new BadCredentialsException(PRIVATE));
        assertFilePreserved(response);
        errors.handle(request, response, new AccessDeniedException(PRIVATE));
        assertFilePreserved(response);
        assertEquals("attachment; filename=fixture.bin", response.getHeader("Content-Disposition"));
    }

    static Stream<RuntimeException> lateFailures() {
        return Stream.of(new AccessDeniedException(PRIVATE), new BadCredentialsException(PRIVATE),
                new IllegalStateException(PRIVATE));
    }

    @ParameterizedTest
    @MethodSource("lateFailures")
    void lateServiceFailureCannotAppendJsonToAnAlreadyCommittedDownload(RuntimeException failure) throws Exception {
        when(service.read()).thenThrow(failure);
        var result = mvc.perform(get("/fixture/committed").header("Authorization", "Bearer " + TOKEN)).andReturn();
        verify(service).read();
        // DispatcherServlet clears the disposition on MockHttpServletResponse before invoking any resolver.
        assertFilePreserved(result.getResponse());
    }

    private static void writeFile(HttpServletResponse response) throws IOException {
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader("Content-Disposition", "attachment; filename=fixture.bin");
        response.getOutputStream().write(FILE);
        response.flushBuffer();
    }

    private static void assertFilePreserved(MockHttpServletResponse response) {
        assertTrue(response.isCommitted());
        assertEquals(200, response.getStatus());
        assertEquals(MediaType.APPLICATION_OCTET_STREAM_VALUE, response.getContentType());
        assertArrayEquals(FILE, response.getContentAsByteArray());
    }
}
