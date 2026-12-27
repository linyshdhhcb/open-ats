package org.openats.modules.file.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.HttpResponseUtils;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.file.service.FileService;
import org.openats.modules.file.vo.FileDownloadVO;
import org.openats.modules.file.vo.FileUploadVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = ApiTagConstants.Support.FILE)
public class FileController extends SupportController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private FileService fileService;

    @Operation(summary = "文件上传 ")
    @PostMapping("/file/upload")
    public ApiResponse<FileUploadVO> upload(@RequestParam MultipartFile file, @RequestParam Integer folder) {
        return fileService.fileUpload(file, folder, identity.currentStaff());
    }

    @Operation(summary = "获取文件URL：根据fileKey ")
    @GetMapping("/file/getFileUrl")
    public ApiResponse<String> getUrl(@RequestParam String fileKey) {
        return fileService.getFileUrl(fileKey);
    }

    @Operation(summary = "下载文件流（根据fileKey） ")
    @GetMapping("/file/downLoad")
    public void downLoad(@RequestParam String fileKey, HttpServletResponse response) throws IOException {
        writeDownload(response, fileService.getDownloadFile(fileKey));
    }

    @GetMapping("/file/avatar")
    public void avatar(HttpServletResponse response) throws IOException {
        writeDownload(response, fileService.getAvatar());
    }

    static void writeDownload(HttpServletResponse response, ApiResponse<FileDownloadVO> result) throws IOException {
        response.setHeader("Cache-Control", "private, no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "default-src 'none'; sandbox");
        if (!result.getOk()) {
            HttpResponseUtils.write(response, result);
            return;
        }
        FileDownloadVO download = result.getData();
        HttpResponseUtils.setDownloadFileHeader(response, download.getMetadata().getFileName(),
                (long) download.getData().length);
        response.getOutputStream().write(download.getData());
    }
}
