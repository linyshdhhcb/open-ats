package org.openats.modules.opening.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.service.OpeningService;
import org.openats.modules.opening.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘职位")
@AuditedAction
@RequiredArgsConstructor
public class OpeningController {
    private final OpeningService service;

    @PostMapping("/opening/queryPage")
    @PreAuthorize("@permission.has('opening:query')")
    @Operation(summary = "查询招聘职位")
    public ApiResponse<PageResult<OpeningVO>> queryPage(@Valid @RequestBody OpeningQueryDTO request) {
        return service.queryPage(request);
    }

    @GetMapping("/opening/detail/{id}")
    @PreAuthorize("@permission.has('opening:query')")
    @Operation(summary = "招聘职位详情")
    public ApiResponse<OpeningVO> detail(@PathVariable("id") Long id) {
        return service.detail(id);
    }

    @PostMapping("/opening/create")
    @PreAuthorize("@permission.has('opening:create')")
    @Operation(summary = "创建招聘职位")
    public ApiResponse<OpeningReceiptVO> create(@Valid @RequestBody OpeningCreateDTO request) {
        return service.create(request);
    }

    @PostMapping("/opening/reassign")
    @PreAuthorize("@permission.has('opening:reassign')")
    @Operation(summary = "改派招聘职位")
    public ApiResponse<OpeningReceiptVO> reassign(@Valid @RequestBody OpeningReassignDTO request) {
        return service.reassign(request);
    }
}
