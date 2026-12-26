package org.openats.modules.file.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileValidationServiceTest {
    @Mock SecurityPolicy policy;
    @InjectMocks FileValidationService service;

    @Test
    void acceptsAtLimitAndRejectsOneByteOver() {
        when(policy.getMaxUploadFileSizeMb()).thenReturn(1L);
        int limit = 1024 * 1024;
        assertTrue(service.checkFile(new MockMultipartFile("file", new byte[limit])).getOk());
        assertFalse(service.checkFile(new MockMultipartFile("file", new byte[limit + 1])).getOk());
    }

    @Test
    void checksFileContentEvenWithAnAllowedClientMimeType() {
        when(policy.isFileDetectFlag()).thenReturn(true);
        byte[] png = {(byte) 0x89, 0x50, 0x4e, 0x47, 13, 10, 26, 10};
        assertTrue(service.checkFile(new MockMultipartFile("file", "test.png", "image/png", png)).getOk());
        byte[] text = "plain text".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(service.checkFile(new MockMultipartFile("file", "test.png", "image/png", text)).getOk());
    }
}
