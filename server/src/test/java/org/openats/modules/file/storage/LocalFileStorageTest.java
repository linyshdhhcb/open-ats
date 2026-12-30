package org.openats.modules.file.storage;

import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.modules.file.enums.FileFolderTypeEnum;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.abort;

class LocalFileStorageTest {
    @TempDir Path temp;
    private static final byte[] CONTENT = {11, 12, 13};
    private final MockMultipartFile file = new MockMultipartFile("file", "合成.pdf", "application/pdf", CONTENT);

    private LocalFileStorage storage(Path root, boolean trailingSlash) {
        var storage = new LocalFileStorage();
        ReflectionTestUtils.setField(storage, "uploadPath", root + (trailingSlash ? "/" : ""));
        return storage;
    }

    @Test
    void roundTripsAllStorageFoldersWithOrWithoutSeparators() throws IOException {
        for (boolean trailingRoot : List.of(true, false)) {
            Path root = temp.resolve("store-" + trailingRoot);
            var storage = storage(root, trailingRoot);
            for (var type : FileFolderTypeEnum.values()) {
                String folder = type.getFolder();
                for (String path : List.of(folder, folder.substring(0, folder.length() - 1))) {
                    var response = storage.upload(file, path);
                    assertTrue(response.getOk());
                    var upload = response.getData();
                    String key = folder + upload.getFileName();
                    assertEquals(key, upload.getFileKey());
                    assertEquals("/support/file/downLoad?fileKey=private%2Fcommon%2F" + upload.getFileName(),
                            upload.getFileUrl());
                    assertTrue(upload.getFileName().matches("[a-f0-9]{32}_[0-9]{14}\\.pdf"));
                    assertArrayEquals(CONTENT, Files.readAllBytes(root.resolve(key)));
                    var download = storage.download(key);
                    assertTrue(download.getOk());
                    assertArrayEquals(CONTENT, download.getData().getData());
                    assertEquals(CONTENT.length, download.getData().getMetadata().getFileSize());
                    assertTrue(storage.delete(key).getOk());
                    assertFalse(Files.exists(root.resolve(key)));
                }
            }
        }
    }

    @Test
    void rejectsInvalidKeysBeforeCreatingOrChangingFiles() throws IOException {
        Path root = Files.createDirectory(temp.resolve("store"));
        var storage = storage(root, true);
        Path original = Files.write(temp.resolve("other.pdf"), CONTENT);
        for (String path : List.of("../other.pdf", "..\\other.pdf", "/private", "C:/private", "a:b",
                "nested/../new", "nested/./new", "nested//new", "nested/%2e%2e/new", "nested/.. /new", "")) {
            assertFalse(storage.upload(file, path).getOk(), path);
            assertFalse(storage.download(path).getOk(), path);
            assertFalse(storage.delete(path).getOk(), path);
        }
        assertArrayEquals(CONTENT, Files.readAllBytes(original));
        try (var entries = Files.list(root)) {
            assertEquals(0, entries.count());
        }
    }

    @Test
    void neverDeletesDirectoriesOrReportsMissingFilesAsDeleted() throws IOException {
        Path root = temp.resolve("store");
        var storage = storage(root, true);
        Path folder = Files.createDirectories(root.resolve("private/common"));
        Path original = Files.write(folder.resolve("keep.pdf"), CONTENT);
        assertFalse(storage.delete("private/common").getOk());
        assertFalse(storage.delete("private/common/missing.pdf").getOk());
        assertArrayEquals(CONTENT, Files.readAllBytes(original));
    }

    @Test
    void deniesSymbolicLinksInFoldersAndFiles() throws IOException {
        Path root = Files.createDirectory(temp.resolve("store"));
        Path other = Files.createDirectory(temp.resolve("other"));
        Path original = Files.write(other.resolve("keep.pdf"), CONTENT);
        try {
            Files.createSymbolicLink(root.resolve("private"), other);
            Files.createSymbolicLink(root.resolve("file.pdf"), original);
        } catch (FileSystemException | UnsupportedOperationException unavailable) {
            abort("Symbolic links unavailable: " + unavailable.getMessage());
        }
        var storage = storage(root, true);
        assertFalse(storage.upload(file, "private/common/").getOk());
        assertFalse(Files.exists(other.resolve("common")));
        for (String key : List.of("private/keep.pdf", "file.pdf")) {
            assertFalse(storage.download(key).getOk());
            assertFalse(storage.delete(key).getOk());
        }
        assertTrue(Files.isSymbolicLink(root.resolve("file.pdf")));
        assertArrayEquals(CONTENT, Files.readAllBytes(original));
    }
}
