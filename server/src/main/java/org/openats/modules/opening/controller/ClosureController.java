package org.openats.modules.opening.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.service.ClosureService;
import org.openats.modules.opening.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@AuditedAction
@RequiredArgsConstructor
public class ClosureController {
    private final ClosureService service;

    @PostMapping("/opening/closePreview")
    @PreAuthorize("@permission.has('opening:close')")
    @Operation(summary = "预览关岗影响")
    public ApiResponse<ClosurePreviewVO> closePreview(@Valid @RequestBody ClosurePreviewDTO input) {
        return service.closePreview(input);
    }

    @PostMapping("/opening/close")
    @PreAuthorize("@permission.has('opening:close')")
    @Operation(summary = "关闭职位")
    public ApiResponse<ClosureReceiptVO> close(@Valid @RequestBody CloseDTO input) {
        return service.close(input);
    }

    @PostMapping("/opening/reopen")
    @PreAuthorize("@permission.has('opening:reopen')")
    @Operation(summary = "重开职位")
    public ApiResponse<ClosureReceiptVO> reopen(@Valid @RequestBody ClosureCommandDTO input) {
        return service.reopen(input);
    }

    @PostMapping("/opening/dispositionPage")
    @PreAuthorize("@permission.has('opening:query')")
    @Operation(summary = "查询历史关岗处置")
    public ApiResponse<PageResult<DispositionVO>> dispositionPage(@Valid @RequestBody DispositionPageDTO input) {
        return service.dispositionPage(input);
    }

    @PostMapping("/opening/resolveDisposition")
    @PreAuthorize("@permission.has('opening:resolveDisposition')")
    @Operation(summary = "核实处置结案")
    public ApiResponse<ClosureReceiptVO> resolveDisposition(@Valid @RequestBody DispositionDTO input) {
        return service.resolveDisposition(input);
    }

    @PostMapping("/opening/reassignDisposition")
    @PreAuthorize("@permission.has('opening:reassignDisposition')")
    @Operation(summary = "交接关岗事项")
    public ApiResponse<ClosureReceiptVO> reassignDisposition(@Valid @RequestBody DispositionDTO input) {
        return service.reassignDisposition(input);
    }
}
