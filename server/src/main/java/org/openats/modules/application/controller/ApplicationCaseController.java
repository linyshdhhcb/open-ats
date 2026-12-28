package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.*;
import org.openats.modules.application.service.ApplicationCaseService;
import org.openats.modules.application.vo.*;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@AuditedAction
@RequiredArgsConstructor
public class ApplicationCaseController {
    private final ApplicationCaseService service;

    @PostMapping("/application/caseTargets")
    @PreAuthorize("@permission.has('application:caseCreate')")
    @Operation(summary = "查询可转荐的目标职位")
    public ApiResponse<PageResult<CaseTargetVO>> caseTargets(@Valid @RequestBody CaseTargetsDTO input) {
        return service.caseTargets(input);
    }

    @PostMapping("/application/caseCreate")
    @PreAuthorize("@permission.has('application:caseCreate')")
    @Operation(summary = "提议跨岗转荐")
    public ApiResponse<CaseReceiptVO> caseCreate(@Valid @RequestBody CaseCreateDTO input) {
        return service.caseCreate(input);
    }

    @PostMapping("/application/casePage")
    @PreAuthorize("@permission.has('application:caseRead')")
    @Operation(summary = "按办理侧查询转荐")
    public ApiResponse<PageResult<CaseVO>> casePage(@Valid @RequestBody CasePageDTO input) {
        return service.casePage(input);
    }

    @PostMapping("/application/caseDetail")
    @PreAuthorize("@permission.has('application:caseRead')")
    @Operation(summary = "按办理侧查询转荐详情")
    public ApiResponse<CaseVO> caseDetail(@Valid @RequestBody CaseDetailDTO input) {
        return service.caseDetail(input);
    }

    @PostMapping("/application/caseDecision")
    @PreAuthorize("@permission.has('application:caseDecision')")
    @Operation(summary = "核实或决定转荐事项")
    public ApiResponse<CaseReceiptVO> caseDecision(@Valid @RequestBody CaseDecisionDTO input) {
        return service.caseDecision(input);
    }
    @PostMapping("/application/correctionPreview")
    @PreAuthorize("@permission.has('application:correct')")
    @Operation(summary = "预览错岗更正")
    public ApiResponse<CorrectionPreviewVO> correctionPreview(@Valid @RequestBody CorrectionPreviewDTO input) {
        return service.correctionPreview(input);
    }
    @PostMapping("/application/correct")
    @PreAuthorize("@permission.has('application:correct')")
    @Operation(summary = "确认错岗更正")
    public ApiResponse<CaseReceiptVO> correct(@Valid @RequestBody CorrectDTO input) {
        return service.correct(input);
    }
    @PostMapping("/application/correctionMetrics")
    @PreAuthorize("@permission.has('application:metricAdjust')")
    @Operation(summary = "核对更正统计")
    public ApiResponse<java.util.List<CorrectionMetricVO>> correctionMetrics(@Valid @RequestBody CorrectionMetricsDTO input) {
        return service.correctionMetrics(input);
    }
}
