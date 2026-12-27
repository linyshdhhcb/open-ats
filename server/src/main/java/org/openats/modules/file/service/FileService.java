package org.openats.modules.file.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.constant.StringConstants;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.EnumUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.file.api.AvatarFiles;
import org.openats.modules.file.dto.FileQueryDTO;
import org.openats.modules.file.entity.FileEntity;
import org.openats.modules.file.enums.FileFolderTypeEnum;
import org.openats.modules.file.mapper.FileMapper;
import org.openats.modules.file.storage.FileStorage;
import org.openats.modules.file.vo.FileDownloadVO;
import org.openats.modules.file.vo.FileUploadVO;
import org.openats.modules.file.vo.FileVO;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class FileService implements AvatarFiles {
    private static final Set<String> AVATAR_TYPES = Set.of("jpg", "jpeg", "png", "gif");

    /**
     * 文件名最大长度
     */
    private static final int FILE_NAME_MAX_LENGTH = 100;

    @Resource
    private FileStorage fileStorageService;

    @Resource
    private FileMapper fileMapper;

    @Resource
    private PermissionChecker permission;

    @Resource
    private FileValidationService fileValidationService;

    /**
     * 文件上传服务
     *
     * @param file
     * @param folderType 文件夹类型
     * @return
     */
    public ApiResponse<FileUploadVO> fileUpload(MultipartFile file, Integer folderType, RequestUser requestUser) {
        var actor = permission.currentStaff();
        if (actor == null || !isStaff(requestUser) || !actor.getUserId().equals(requestUser.getUserId())) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        FileFolderTypeEnum folderTypeEnum = EnumUtils.getEnumByValue(folderType, FileFolderTypeEnum.class);
        if (null == folderTypeEnum) {
            return ApiResponse.userErrorParam("文件夹错误");
        }

        if (null == file || file.getSize() == 0) {
            return ApiResponse.userErrorParam("上传文件不能为空");
        }

        // 校验文件名称
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.isBlank(originalFilename)) {
            return ApiResponse.userErrorParam("上传文件名称不能为空");
        }

        if (originalFilename.length() > FILE_NAME_MAX_LENGTH) {
            return ApiResponse.userErrorParam("文件名称最大长度为：" + FILE_NAME_MAX_LENGTH);
        }

        // 校验文件大小以及安全性
        ApiResponse<String> validateFile = fileValidationService.checkFile(file);
        if (!validateFile.getOk()) {
            return ApiResponse.error(validateFile);
        }

        // 进行上传
        ApiResponse<FileUploadVO> response = fileStorageService.upload(file, folderTypeEnum.getFolder());
        if (!response.getOk()) {
            return response;
        }

        // 上传成功 保存记录数据库
        FileUploadVO uploadVO = response.getData();
        FileEntity fileEntity = new FileEntity();
        fileEntity.setFolderType(folderTypeEnum.getValue());
        fileEntity.setFileName(originalFilename);
        fileEntity.setFileSize(file.getSize());
        fileEntity.setFileKey(uploadVO.getFileKey());
        fileEntity.setFileType(uploadVO.getFileType());
        fileEntity.setCreatorId(actor.getUserId());
        fileEntity.setCreatorName(actor.getUserName());
        fileEntity.setCreatorUserType(actor.getUserType().getValue());
        fileMapper.insert(fileEntity);

        // 将fileId 返回给前端
        uploadVO.setFileId(fileEntity.getFileId());

        return response;
    }

    private static boolean isStaff(RequestUser user) {
        return user != null && user.getUserId() != null && user.getUserType() == UserTypeEnum.ADMIN_EMPLOYEE;
    }

    private static boolean owns(RequestUser user, FileVO file) {
        return user.getUserId().equals(file.getCreatorId())
                && user.getUserType().getValue().equals(file.getCreatorUserType());
    }

    private static boolean isAvatar(FileVO file) {
        return file.getFileType() != null && AVATAR_TYPES.contains(file.getFileType().toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean ownsAvatar(String fileKey) {
        var user = permission.currentStaff();
        if (user == null || StringUtils.isBlank(fileKey)) {
            return false;
        }
        FileVO file = fileMapper.getByFileKey(fileKey);
        return file != null && fileKey.equals(file.getFileKey()) && owns(user, file) && isAvatar(file);
    }

    /** 整批校验通过后才生成链接，保持原有顺序及重复项。 */
    public List<FileVO> getFileList(List<String> fileKeyList) {
        var user = permission.currentStaff();
        if (user == null || CollectionUtils.isEmpty(fileKeyList)
                || fileKeyList.stream().anyMatch(StringUtils::isBlank)) {
            return List.of();
        }
        Set<String> keys = new LinkedHashSet<>(fileKeyList);
        Map<String, FileVO> files = fileMapper.selectByFileKeyList(keys)
                .stream().collect(Collectors.toMap(FileVO::getFileKey, Function.identity()));
        if (!files.keySet().equals(keys)
                || (files.values().stream().anyMatch(file -> !owns(user, file)) && !permission.has("support:file:query"))) {
            return List.of();
        }
        for (FileVO file : files.values()) {
            ApiResponse<String> url = fileStorageService.getFileUrl(file.getFileKey());
            if (!url.getOk()) {
                return List.of();
            }
            file.setFileUrl(url.getData());
        }
        return fileKeyList.stream().map(files::get).toList();
    }

    public ApiResponse<String> getFileUrl(String fileKeys) {
        if (StringUtils.isBlank(fileKeys)) {
            return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR);
        }
        List<FileVO> files = getFileList(List.of(fileKeys.split(StringConstants.SEPARATOR, -1)));
        if (files.isEmpty()) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        return ApiResponse.ok(files.stream().map(FileVO::getFileUrl).collect(Collectors.joining(StringConstants.SEPARATOR)));
    }

    public ApiResponse<FileDownloadVO> getAvatar() {
        var user = permission.currentStaff();
        return download(user == null ? null : user.getAvatar(), true);
    }

    public ApiResponse<FileDownloadVO> getDownloadFile(String fileKey) {
        return download(fileKey, false);
    }

    private ApiResponse<FileDownloadVO> download(String fileKey, boolean avatar) {
        var user = permission.currentStaff();
        if (user == null || StringUtils.isBlank(fileKey)) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        FileVO file = fileMapper.getByFileKey(fileKey);
        if (file == null || !fileKey.equals(file.getFileKey())
                || (avatar && !isAvatar(file))
                || (!owns(user, file) && (avatar || !permission.has("support:file:query")))) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        ApiResponse<FileDownloadVO> result = fileStorageService.download(file.getFileKey());
        if (result.getOk()) {
            result.getData().getMetadata().setFileName(file.getFileName());
        }
        return result;
    }

    /**
     * 分页查询
     */
    public PageResult<FileVO> queryPage(FileQueryDTO queryForm) {
        Page<?> page = PageQueryUtils.convert2PageQuery(queryForm);
        List<FileVO> list = fileMapper.queryPage(page, queryForm);
        return PageQueryUtils.convert2PageResult(page, list);
    }

}
