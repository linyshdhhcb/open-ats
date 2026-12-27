package org.openats.modules.file.controller;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.openats.modules.file.service.FileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 兼容旧本地路径。请求须经过 Spring Security 认证和文件授权，不直接映射磁盘目录。 */
@RestController
@RequiredArgsConstructor
public class PrivateFileController {
    private final FileService fileService;

    @GetMapping("/upload/{*path}")
    public void download(@PathVariable String path, HttpServletResponse response) throws IOException {
        String key = path.startsWith("/") ? path.substring(1) : path;
        FileController.writeDownload(response, fileService.getDownloadFile(key));
    }
}
