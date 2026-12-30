package org.openats.modules.file.storage;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import jakarta.annotation.Resource;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.TextUtils;
import org.openats.modules.file.config.FileConfig;
import org.openats.modules.file.enums.FileFolderTypeEnum;
import org.openats.modules.file.vo.FileDownloadVO;
import org.openats.modules.file.vo.FileMetadataVO;
import org.openats.modules.file.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

/**
 * 云计算 实现
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
public class CloudFileStorage implements FileStorage {

    /**
     * 自定义元数据 文件名称
     */
    private static final String USER_METADATA_FILE_NAME = "file-name";

    /**
     * 自定义元数据 文件格式
     */
    private static final String USER_METADATA_FILE_FORMAT = "file-format";

    /**
     * 自定义元数据 文件大小
     */
    private static final String USER_METADATA_FILE_SIZE = "file-size";

    @Resource
    private S3Client s3Client;

    @Resource
    private FileConfig cloudConfig;

    @Override
    public ApiResponse<FileUploadVO> upload(MultipartFile file, String path) {
        // 设置文件 key
        String originalFileName = file.getOriginalFilename();
        if (TextUtils.isEmpty(originalFileName)) {
            return ApiResponse.userErrorParam("上传文件名为空");
        }

        String fileType = FilenameUtils.getExtension(originalFileName);
        String uuid = IdUtil.fastSimpleUUID();
        String time = LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.PURE_DATETIME_FORMATTER);
        String fileKey = path + uuid + "_" + time + "." + fileType;

        // 文件名称 URL 编码
        String urlEncoderFilename;
        urlEncoderFilename = URLEncoder.encode(originalFileName, StandardCharsets.UTF_8);
        Map<String, String> userMetadata = new HashMap<>(10);
        userMetadata.put(USER_METADATA_FILE_NAME, urlEncoderFilename);
        userMetadata.put(USER_METADATA_FILE_FORMAT, fileType);
        userMetadata.put(USER_METADATA_FILE_SIZE, String.valueOf(file.getSize()));

        // 根据文件路径获取并设置访问权限
        ObjectCannedACL acl = this.getACL(path);
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(cloudConfig.getCloudBucketName())
                .key(fileKey)
                .metadata(userMetadata)
                .contentLength(file.getSize())
                .contentType(this.getContentType(fileType))
                .contentEncoding(StandardCharsets.UTF_8.name())
                .contentDisposition("attachment;filename=" + urlEncoderFilename)
                .acl(acl)
                .build();
        try {
            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));
        } catch (IOException e) {
            log.error("文件上传失败，异常类型 {}", e.getClass().getSimpleName());
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "上传失败");
        }
        // 返回上传结果
        FileUploadVO uploadVO = new FileUploadVO();
        uploadVO.setFileName(originalFileName);
        uploadVO.setFileType(fileType);
        uploadVO.setFileUrl(getFileUrl(fileKey).getData());
        uploadVO.setFileKey(fileKey);
        uploadVO.setFileSize(file.getSize());
        return ApiResponse.ok(uploadVO);
    }

    /**
     * 获取文件url
     *
     * @param fileKey 文件key
     * @return url
     */
    @Override
    public ApiResponse<String> getFileUrl(String fileKey) {
        if (StringUtils.isBlank(fileKey)) {
            return ApiResponse.userErrorParam("文件不存在，key为空");
        }

        // 私有对象只返回受控的应用地址，后续每次读取重新验证权限。
        if (getACL(fileKey) == ObjectCannedACL.PUBLIC_READ) {
            return ApiResponse.ok(cloudConfig.getCloudPublicUrlPrefix() + fileKey);
        }
        return ApiResponse.ok(FileStorage.privateUrl(fileKey));
    }

    /**
     * 流式下载（名称为原文件）
     */
    @Override
    public ApiResponse<FileDownloadVO> download(String key) {

        //获取oss对象
        GetObjectRequest getObjectRequest = GetObjectRequest.builder().bucket(cloudConfig.getCloudBucketName()).key(key).build();
        ResponseBytes<GetObjectResponse> s3ClientObject = s3Client.getObject(getObjectRequest, ResponseTransformer.toBytes());

        // 输入流转换为字节流
        byte[] buffer = s3ClientObject.asByteArray();
        FileDownloadVO fileDownloadVO = new FileDownloadVO();
        fileDownloadVO.setData(buffer);
        FileMetadataVO metadata = new FileMetadataVO();
        metadata.setFileSize((long) buffer.length);
        metadata.setFileFormat(FilenameUtils.getExtension(key));
        fileDownloadVO.setMetadata(metadata);
        return ApiResponse.ok(fileDownloadVO);
    }

    /**
     * 根据文件夹路径 返回对应的访问权限
     *
     * @param fileKey 文件key
     * @return 权限
     */
    private ObjectCannedACL getACL(String fileKey) {
        // 公用读
        if (fileKey.startsWith(FileFolderTypeEnum.FOLDER_PUBLIC + "/")) {
            return ObjectCannedACL.PUBLIC_READ;
        }
        // 其他默认私有读写
        return ObjectCannedACL.PRIVATE;
    }

    /**
     * 单个删除文件
     * 根据 file key 删除文件
     * ps：不能删除fileKey不为空的文件夹
     *
     * @param fileKey 文件or文件夹
     */
    @Override
    public ApiResponse<String> delete(String fileKey) {
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder().bucket(cloudConfig.getCloudBucketName()).key(fileKey).build();
        s3Client.deleteObject(deleteObjectRequest);
        return ApiResponse.ok();
    }

}
