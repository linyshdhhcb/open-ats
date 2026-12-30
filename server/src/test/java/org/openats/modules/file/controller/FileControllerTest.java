package org.openats.modules.file.controller;

import jakarta.servlet.Filter;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.config.CorsFilterConfig;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.openats.modules.file.service.FileService;
import org.openats.modules.file.storage.CloudFileStorage;
import org.openats.modules.file.vo.FileDownloadVO;
import org.openats.modules.file.vo.FileMetadataVO;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringJUnitWebConfig(FileControllerTest.Setup.class)
@TestPropertySource(properties = {"spring.profiles.active=test", "access-control-allow-origin=http://localhost:8081"})
class FileControllerTest {
    @EnableWebMvc
    @Import({StaffAuthenticationConfiguration.class, CorsFilterConfig.class,
            FileController.class})
    static class Setup {}

    @Autowired WebApplicationContext context;
    @MockitoBean StaffSessions sessions;
    @MockitoBean EmployeeDirectory directory;
    @MockitoBean EmployeeAccess access;
    @MockitoBean FileService files;

    private static final String KEY = "private/common/photo.png";

    private String staffToken() {
        var token = "a".repeat(64);
        var employee = new EmployeeProfile();
        employee.setEmployeeId(42L);
        employee.setAdministratorFlag(false);
        employee.setDisabledFlag(false);
        employee.setDeletedFlag(false);
        when(sessions.authenticate(token)).thenReturn(42L);
        when(directory.findById(42L)).thenReturn(employee);
        when(access.authorities(employee)).thenReturn(new EmployeeAccess.Grants(Set.of(), List.of(), Set.of()));
        return token;
    }

    @Test
    void uploadPassesOnlyTheAuthenticatedActorToTheService() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        var file = new MockMultipartFile("file", "test.png", "image/png", new byte[]{1});
        String route = "/support/file/upload";
        mvc.perform(multipart(route).file(file).param("folder", "1"))
                .andExpect(jsonPath("$.code").value(30007));
        verifyNoInteractions(files);

        var identity = context.getBean(CurrentStaff.class);
        when(files.fileUpload(any(), eq(1), any())).thenAnswer(invocation -> {
            assertEquals(42L, identity.currentStaffId());
            assertSame(identity.currentStaff(), invocation.getArgument(2));
            return ApiResponse.ok();
        });
        mvc.perform(multipart(route).file(file).param("folder", "1").param("employeeId", "999")
                        .header("Authorization", "Bearer " + staffToken()))
                .andExpect(jsonPath("$.code").value(0));
        verify(files).fileUpload(any(), eq(1), any());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/support/file/downLoad", "/support/file/avatar"})
    void downloadsUseSessionAndReturnUncachedAttachments(String route) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        var anonymous = mvc.perform(get(route).param("fileKey", KEY)).andReturn().getResponse();
        assertTrue(anonymous.getContentAsString().contains(String.valueOf(UserErrorCodeEnum.LOGIN_STATE_INVALID.getCode())));
        verifyNoInteractions(files);
        var token = staffToken();
        var data = new FileDownloadVO();
        data.setMetadata(new FileMetadataVO());
        data.getMetadata().setFileName("test.png");
        data.setData(new byte[]{12, 13, 14});
        if (route.endsWith("/avatar")) {
            when(files.getAvatar()).thenReturn(ApiResponse.ok(data));
        } else {
            when(files.getDownloadFile(KEY)).thenReturn(ApiResponse.ok(data));
        }
        var response = mvc.perform(get(route).param("fileKey", KEY).header("Authorization", "Bearer " + token))
                .andReturn().getResponse();
        assertArrayEquals(data.getData(), response.getContentAsByteArray());
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
        assertTrue(response.getHeader("Cache-Control").contains("no-store"));
        assertTrue(response.getHeader("Content-Disposition").startsWith("attachment;"));
        assertTrue(response.getContentType().startsWith("image/png"));
    }

    @Test
    void privateCloudLinksStayBehindApplicationAuthorization() {
        String url = new CloudFileStorage().getFileUrl(KEY).getData();
        assertEquals("/support/file/downLoad?fileKey=private%2Fcommon%2Fphoto.png",url);
    }

    @Test
    void retiredPathNeverDispatchesToStorage() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        var result = mvc.perform(get("/upload/" + KEY).header("Authorization","Bearer "+staffToken())).andReturn();
        assertEquals(404,result.getResponse().getStatus());
        verifyNoInteractions(files);
    }
}
