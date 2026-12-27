package org.openats.modules.file.storage;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.net.NetUtil;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.TextUtils;
import org.openats.modules.file.vo.FileDownloadVO;
import org.openats.modules.file.vo.FileMetadataVO;
import org.openats.modules.file.vo.FileUploadVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

/**
 * 本地存储 实现
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
public class LocalFileStorage implements FileStorage {

    private static final Pattern KEY_SEGMENT = Pattern.compile("[\\p{L}\\p{N}_-]+(?:\\.[\\p{L}\\p{N}_-]+)*");

    public static final String UPLOAD_MAPPING = "/upload";

    @Value("${file.storage.local.upload-path}")
    private String uploadPath;

    @Value("${file.storage.local.url-prefix}")
    private String urlPrefix;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Value("${server.port}")
    private String port;

    @PostConstruct
    public void initUrlPrefix() {
        if (TextUtils.isNotEmpty(urlPrefix)) {
            return;
        }

        String localhostIp = NetUtil.getLocalhostStr();
        String finalContextPath = contextPath.startsWith("/") ? contextPath : "/" + contextPath;
        if (finalContextPath.endsWith("/")) {
            finalContextPath = finalContextPath.substring(0, finalContextPath.length() - 1);
        }
        urlPrefix = "http://" + localhostIp + ":" + port + finalContextPath + UPLOAD_MAPPING;
        urlPrefix = urlPrefix.endsWith("/") ? urlPrefix : urlPrefix + "/";
    }

    @Override
    public ApiResponse<FileUploadVO> upload(MultipartFile multipartFile, String path) {
        if (null == multipartFile) {
            return ApiResponse.userErrorParam("上传文件不能为空");
        }
        if (StringUtils.isBlank(path)) {
            return ApiResponse.userErrorParam("文件夹错误");
        }
        String folder = path.endsWith("/") ? path : path + "/";
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String time = LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.PURE_DATETIME_FORMATTER);
        try {
            String fileType = FilenameUtils.getExtension(multipartFile.getOriginalFilename());
            String name = uuid + "_" + time + (TextUtils.isNotEmpty(fileType) ? "." + fileType : "");
            String key = folder + name;
            Path target = resolveFile(key, true);
            writeNewFile(multipartFile, target);

            FileUploadVO upload = new FileUploadVO();
            upload.setFileUrl(this.generateFileUrl(key));
            upload.setFileName(name);
            upload.setFileKey(key);
            upload.setFileSize(multipartFile.getSize());
            upload.setFileType(fileType);
            return ApiResponse.ok(upload);
        } catch (IllegalArgumentException e) {
            return ApiResponse.userErrorParam("文件路径无效");
        } catch (IOException e) {
            log.error("本地文件上传失败，异常类型 {}", e.getClass().getSimpleName());
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "上传失败");
        }
    }

    // 文件键只使用服务端生成的相对路径，先校验全部分段，再逐级创建及检查目录。
    private Path resolveFile(String key, boolean createParents) throws IOException {
        if (StringUtils.isBlank(uploadPath) || StringUtils.isBlank(key)) {
            throw new IllegalArgumentException();
        }
        for (String segment : key.split("/", -1)) {
            if (segment.length() > 255 || !KEY_SEGMENT.matcher(segment).matches()) {
                throw new IllegalArgumentException();
            }
        }
        Path root = Path.of(uploadPath).toAbsolutePath().normalize();
        if (createParents) {
            Files.createDirectories(root);
        }
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException();
        }
        root = root.toRealPath();
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root) || target.equals(root)) {
            throw new IllegalArgumentException();
        }
        Path directory = root;
        for (Path segment : root.relativize(target.getParent())) {
            directory = directory.resolve(segment);
            if (createParents) {
                Files.createDirectories(directory);
            }
            if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS) || !directory.toRealPath().equals(directory)) {
                throw new IllegalArgumentException();
            }
        }
        if (!createParents && !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException();
        }
        return target;
    }

    private static void writeNewFile(MultipartFile file, Path target) throws IOException {
        boolean created = false;
        try (InputStream in = file.getInputStream();
             OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, LinkOption.NOFOLLOW_LINKS)) {
            created = true;
            in.transferTo(out);
        } catch (IOException e) {
            if (created) {
                Files.deleteIfExists(target);
            }
            throw e;
        }
    }

    /**
     * 生成fileUrl地址
     *
     * @param filePath
     * @return
     */
    public String generateFileUrl(String filePath) {
        return urlPrefix + filePath;
    }

    /**
     * 获取文件Url
     *
     * @param fileKey
     * @return
     */
    @Override
    public ApiResponse<String> getFileUrl(String fileKey) {
        if (StringUtils.isBlank(fileKey)) {
            return ApiResponse.userErrorParam("文件不存在，key为空");
        }

        String fileUrl = this.generateFileUrl(fileKey);
        return ApiResponse.ok(fileUrl);
    }

    /**
     * 文件下载
     *
     * @param fileKey
     * @return
     */
    @Override
    public ApiResponse<FileDownloadVO> download(String fileKey) {
        try {
            Path target = resolveFile(fileKey, false);
            try (InputStream in = Files.newInputStream(target, LinkOption.NOFOLLOW_LINKS)) {
                FileDownloadVO download = new FileDownloadVO();
                download.setData(in.readAllBytes());
                FileMetadataVO metadata = new FileMetadataVO();
                metadata.setFileName(target.getFileName().toString());
                metadata.setFileSize((long) download.getData().length);
                metadata.setFileFormat(FilenameUtils.getExtension(metadata.getFileName()));
                download.setMetadata(metadata);
                return ApiResponse.ok(download);
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.userErrorParam("文件不存在或路径无效");
        } catch (IOException e) {
            log.error("本地文件下载失败，异常类型 {}", e.getClass().getSimpleName());
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "文件下载失败");
        }
    }

    @Override
    public ApiResponse<String> delete(String fileKey) {
        try {
            Files.delete(resolveFile(fileKey, false));
            return ApiResponse.ok();
        } catch (IllegalArgumentException e) {
            return ApiResponse.userErrorParam("文件不存在或路径无效");
        } catch (IOException e) {
            log.error("本地文件删除失败，异常类型 {}", e.getClass().getSimpleName());
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "文件删除失败");
        }
    }
}
