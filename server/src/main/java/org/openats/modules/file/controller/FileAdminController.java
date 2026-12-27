package org.openats.modules.file.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.file.dto.FileQueryDTO;
import org.openats.modules.file.service.FileService;
import org.openats.modules.file.vo.FileVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件服务
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = ApiTagConstants.Support.FILE)
public class FileAdminController extends SupportController {

    @Resource
    private FileService fileService;

    @Operation(summary = "分页查询 ")
    @PostMapping("/file/queryPage")
    @PreAuthorize("@permission.has('support:file:query')")
    public ApiResponse<PageResult<FileVO>> queryPage(@RequestBody @Valid FileQueryDTO queryForm) {
        return ApiResponse.ok(fileService.queryPage(queryForm));
    }

}
