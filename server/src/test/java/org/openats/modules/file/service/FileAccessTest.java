package org.openats.modules.file.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.file.mapper.FileMapper;
import org.openats.modules.file.storage.FileStorage;
import org.openats.modules.file.vo.*;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileAccessTest {
    private static final String KEY = "private/common/photo.png";
    private static final String SECOND = "private/common/other.png";
    @Mock FileMapper mapper;
    @Mock(answer = org.mockito.Answers.RETURNS_DEEP_STUBS) FileStorage storage;
    @Mock(answer = org.mockito.Answers.RETURNS_DEEP_STUBS) FileValidationService validation;
    @Spy PermissionChecker permission = new PermissionChecker();
    @InjectMocks FileService service;

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    private void login(boolean admin) {
        StaffTestIdentity.login(42L, admin, KEY);
    }

    private FileVO record(String key, long id) {
        var file = new FileVO();
        file.setFileKey(key);
        file.setCreatorUserType(1);
        file.setCreatorId(id);
        file.setFileType("png");
        file.setFileName("test.png");
        return file;
    }

    @ParameterizedTest
    @CsvSource({"42,1,false,false,true", "42,2,false,false,false", "43,1,false,false,false",
            "43,1,true,false,true", "43,1,false,true,true", "43,1,true,true,true"})
    void downloadAccess(long id, int type, boolean admin, boolean grant, boolean expected) {
        StaffTestIdentity.login(42L, admin, KEY, grant ? new String[]{"support:file:query"} : new String[0]);
        var file = record(KEY, id);
        file.setCreatorUserType(type);
        when(mapper.getByFileKey(KEY)).thenReturn(file);
        if (expected) {
            var result = new FileDownloadVO();
            result.setMetadata(new FileMetadataVO());
            when(storage.download(KEY)).thenReturn(ApiResponse.ok(result));
        }
        var response = service.getDownloadFile(KEY);
        assertEquals(expected, response.getOk());
        if (expected) assertEquals("test.png", response.getData().getMetadata().getFileName());
        else verifyNoInteractions(storage);
    }

    @ParameterizedTest
    @CsvSource({"42,PNG,true", "42,pdf,false", "43,jpg,false"})
    void evenAdministratorsCanOnlyBindAndLoadOwnAvatar(long id, String type, boolean expected) {
        login(true);
        var file = record(KEY, id);
        file.setFileType(type);
        when(mapper.getByFileKey(KEY)).thenReturn(file);
        assertEquals(expected, service.ownsAvatar(KEY));
        if (expected) {
            var result = new FileDownloadVO();
            result.setMetadata(new FileMetadataVO());
            when(storage.download(KEY)).thenReturn(ApiResponse.ok(result));
        }
        assertEquals(expected, service.getAvatar().getOk());
        if (!expected) verifyNoInteractions(storage);
    }

    @Test
    void mixedBatchDeniesEverythingBeforeIssuingAnyUrl() {
        login(false);
        when(mapper.selectByFileKeyList(Set.of(KEY, SECOND)))
                .thenReturn(List.of(record(KEY, 42), record(SECOND, 43)));
        assertFalse(service.getFileUrl(KEY + "," + SECOND).getOk());
        assertTrue(service.getFileList(List.of(SECOND, KEY)).isEmpty());
        verifyNoInteractions(storage);
    }

    @Test
    void ownerUrlsPreserveOrderAndDuplicates() {
        login(false);
        when(mapper.selectByFileKeyList(Set.of(KEY, SECOND)))
                .thenReturn(List.of(record(SECOND, 42), record(KEY, 42)));
        when(storage.getFileUrl(KEY)).thenReturn(ApiResponse.ok("a"));
        when(storage.getFileUrl(SECOND)).thenReturn(ApiResponse.ok("b"));
        assertEquals("a,b,a", service.getFileUrl(KEY + "," + SECOND + "," + KEY).getData());
        verify(storage).getFileUrl(KEY);
    }

    @Test
    void missingAndUnknownRecordsNeverReachStorage() {
        login(true);
        assertFalse(service.getFileUrl(KEY).getOk());
        assertFalse(service.getDownloadFile(KEY).getOk());
        verifyNoInteractions(storage);
    }

    @Test
    void clearedSecurityContextCannotGrantFileAccess() {
        var actor = StaffTestIdentity.login(42L, true, KEY);
        SecurityContextHolder.clearContext();
        assertFalse(service.fileUpload(new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}),
                1, actor).getOk());
        assertFalse(service.getDownloadFile(KEY).getOk());
        assertFalse(service.ownsAvatar(KEY));
        verifyNoInteractions(mapper, storage, validation);
    }

    @Test
    void anonymousAccessStopsBeforeLookupOrUpload() {
        assertFalse(service.fileUpload(new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}),
                1, null).getOk());
        assertFalse(service.getFileUrl(KEY).getOk());
        assertFalse(service.getDownloadFile(KEY).getOk());
        verifyNoInteractions(mapper, storage, validation);
    }
}
