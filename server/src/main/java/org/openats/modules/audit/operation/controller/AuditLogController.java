package org.openats.modules.audit.operation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.audit.operation.dto.OperateLogQueryDTO;
import org.openats.modules.audit.operation.service.OperateLogService;
import org.openats.modules.audit.operation.vo.OperateLogVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 *  操作日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = ApiTagConstants.Support.OPERATE_LOG)
public class AuditLogController extends SupportController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private OperateLogService operateLogService;

    @Operation(summary = "分页查询")
    @PostMapping("/operateLog/page/query")
    @PreAuthorize("@permission.has('support:operateLog:query')")
    public ApiResponse<PageResult<OperateLogVO>> queryByPage(@RequestBody OperateLogQueryDTO queryForm) {
        return operateLogService.queryByPage(queryForm);
    }

    @Operation(summary = "详情")
    @GetMapping("/operateLog/detail/{operateLogId}")
    @PreAuthorize("@permission.has('support:operateLog:detail')")
    public ApiResponse<OperateLogVO> detail(@PathVariable Long operateLogId) {
        return operateLogService.detail(operateLogId);
    }

    @Operation(summary = "分页查询当前登录人信息")
    @PostMapping("/operateLog/page/query/login")
    public ApiResponse<PageResult<OperateLogVO>> queryByPageLogin(@RequestBody OperateLogQueryDTO queryForm) {
        RequestUser requestUser = identity.currentStaff();
        queryForm.setOperateUserId(requestUser.getUserId());
        queryForm.setOperateUserType(requestUser.getUserType().getValue());
        return operateLogService.queryByPage(queryForm);
    }

}
