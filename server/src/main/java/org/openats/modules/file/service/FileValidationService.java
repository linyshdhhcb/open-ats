package org.openats.modules.file.service;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.tika.config.TikaConfig;
import org.apache.tika.exception.TikaException;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MimeTypes;
import org.openats.common.response.ApiResponse;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 三级等保 文件 相关
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
@Slf4j
public class FileValidationService {

    @Resource
    private SecurityPolicy securityPolicy;

    // 定义白名单MIME类型
    private static final List<String> ALLOWED_MIME_TYPES = Arrays.asList("application/json", "application/zip", "application/x-7z-compressed", "application/pdf", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.ms-works", "text/csv", "audio/*", "video/*",
            // 图片类型 svg有安全隐患，所以不使用"image/*"
            "image/jpeg", "image/png", "image/gif", "image/bmp");

    /**
     * 检测文件安全类型
     */
    public ApiResponse<String> checkFile(MultipartFile file) {

        // 检验文件大小
        if (securityPolicy.getMaxUploadFileSizeMb() > 0) {
            long maxSize = securityPolicy.getMaxUploadFileSizeMb() * 1024 * 1024;
            if (file.getSize() > maxSize) {
                return ApiResponse.userErrorParam("上传文件最大为:" + securityPolicy.getMaxUploadFileSizeMb() + " mb");
            }
        }

        // 文件类型安全检测
        if (securityPolicy.isFileDetectFlag()) {
            String fileType = getFileMimeType(file);
            if (ALLOWED_MIME_TYPES.stream().noneMatch(allowedType -> matchesMimeType(fileType, allowedType))) {
                return ApiResponse.userErrorParam("禁止上传此文件类型");
            }
        }

        return ApiResponse.ok();
    }

    /**
     * 获取文件的 MIME 类型
     *
     * @param file 要检查的文件
     * @return 文件的 MIME 类型
     */
    public static String getFileMimeType(MultipartFile file) {
        InputStream inputStream = null;
        try {
            inputStream = file.getInputStream();
            TikaConfig tika = new TikaConfig();
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, file.getOriginalFilename());
            TikaInputStream stream = TikaInputStream.get(inputStream);
            MediaType mimetype = tika.getDetector().detect(stream, metadata);
            return mimetype.toString();
        } catch (IOException | TikaException e) {
            log.error(e.getMessage(), e);
            return MimeTypes.OCTET_STREAM;
        } finally {
            IOUtils.closeQuietly(inputStream);
        }
    }

    /**
     * 检查文件的 MIME 类型是否与指定的MIME 类型匹配（支持通配符）
     *
     * @param fileType 文件的 MIME 类型
     * @param mimetype MIME 类型（支持通配符）
     * @return 是否匹配
     */
    private static boolean matchesMimeType(String fileType, String mimetype) {
        if (mimetype.endsWith("/*")) {
            String prefix = mimetype.substring(0, mimetype.length() - 1);
            return fileType.startsWith(prefix);
        } else {
            return fileType.equalsIgnoreCase(mimetype);
        }
    }
}
