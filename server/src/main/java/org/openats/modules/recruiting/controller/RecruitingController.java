package org.openats.modules.recruiting.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.recruiting.dto.*;
import org.openats.modules.recruiting.service.RecruitingService;
import org.openats.modules.recruiting.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘分工")
@AuditedAction
@RequiredArgsConstructor
public class RecruitingController {
    private final RecruitingService service;

    @GetMapping("/recruiting/context")
    @Operation(summary = "我的招聘范围")
    public ApiResponse<RecruitingContextVO> context() {
        return service.context();
    }

    @GetMapping("/recruiting/choices")
    @Operation(summary = "按招聘操作选择人员")
    public ApiResponse<RecruitingChoicesVO> choices(@RequestParam(defaultValue = "") String purpose,
            @RequestParam(required = false) Long companyId, @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "") String approvalRef) {
        return service.choices(purpose, companyId, departmentId, approvalRef);
    }

    @PostMapping("/recruiting/initialize")
    @AdministratorOnly
    @Operation(summary = "按核准名单初始化招聘主体")
    public ApiResponse<RecruitingReceiptVO> initialize(@Valid @RequestBody RecruitingInitializeDTO request) {
        return service.initialize(request);
    }

    @PostMapping("/recruiting/assignments")
    @PreAuthorize("@permission.has('recruiting:assignment:query')")
    @Operation(summary = "查询招聘分工")
    public ApiResponse<PageResult<AssignmentVO>> assignments(@Valid @RequestBody RecruitingQueryDTO request) {
        return service.assignments(request);
    }

    @PostMapping("/recruiting/grant")
    @PreAuthorize("@permission.has('recruiting:assignment:grant')")
    @Operation(summary = "授予招聘分工")
    public ApiResponse<RecruitingReceiptVO> grant(@Valid @RequestBody RecruitingGrantDTO request) {
        return service.grant(request);
    }

    @PostMapping("/recruiting/revoke")
    @PreAuthorize("@permission.has('recruiting:assignment:revoke')")
    @Operation(summary = "撤销招聘分工")
    public ApiResponse<RecruitingReceiptVO> revoke(@Valid @RequestBody RecruitingRevokeDTO request) {
        return service.revoke(request);
    }
}
