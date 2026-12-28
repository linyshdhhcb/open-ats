package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.application.dto.*;
import org.openats.modules.application.service.FlowService;
import org.openats.modules.application.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘流程")
@AuditedAction
@RequiredArgsConstructor
public class FlowController {
    private final FlowService service;

    @PostMapping("/application/flow/queryPage")
    @PreAuthorize("@permission.has('application:flowRead')")
    @Operation(summary = "查询招聘流程")
    public ApiResponse<PageResult<FlowVO>> queryPage(@Valid @RequestBody FlowQueryDTO request) {
        return service.queryPage(request);
    }

    @PostMapping("/application/flow/detail")
    @PreAuthorize("@permission.has('application:flowRead')")
    @Operation(summary = "读取流程定义")
    public ApiResponse<FlowVO> detail(@Valid @RequestBody FlowDetailDTO request) {
        return service.detail(request);
    }

    @PostMapping("/application/flow/save")
    @PreAuthorize("@permission.has('application:flowEdit')")
    @Operation(summary = "保存流程草稿")
    public ApiResponse<FlowReceiptVO> save(@Valid @RequestBody FlowSaveDTO request) {
        return service.save(request);
    }

    @PostMapping("/application/flow/publish")
    @PreAuthorize("@permission.has('application:flowPublish')")
    @Operation(summary = "发布招聘流程")
    public ApiResponse<FlowReceiptVO> publish(@Valid @RequestBody FlowDecisionDTO request) {
        return service.publish(request);
    }

    @PostMapping("/application/flow/retire")
    @PreAuthorize("@permission.has('application:flowRetire')")
    @Operation(summary = "停用招聘流程")
    public ApiResponse<FlowReceiptVO> retire(@Valid @RequestBody FlowDecisionDTO request) {
        return service.retire(request);
    }
}
