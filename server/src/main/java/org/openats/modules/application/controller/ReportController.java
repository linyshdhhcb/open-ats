package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ReportDTO;
import org.openats.modules.application.service.ReportService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘统计")
@AuditedAction
@RequiredArgsConstructor
public class ReportController {
    private final ReportService service;

    @PostMapping("/application/report/filters")
    @PreAuthorize("@permission.has('report:query')")
    @Operation(summary = "仅返回有效分工内的筛选项")
    public ApiResponse<ReportService.Filters> filters() {
        return service.filters();
    }

    @PostMapping("/application/report/query")
    @PreAuthorize("@permission.has('report:query')")
    @Operation(summary = "授权汇总与历史对照")
    public ApiResponse<ReportService.Report> query(@Valid @RequestBody ReportDTO input) {
        return service.report(input,false);
    }

    @PostMapping("/application/report/publish")
    @PreAuthorize("@permission.has('report:publish')")
    @Operation(summary = "保存本人口径快照")
    public ApiResponse<ReportService.Report> publish(@Valid @RequestBody ReportDTO input) {
        return service.report(input,true);
    }

    @PostMapping("/application/report/detail")
    @PreAuthorize("@permission.has('report:detail')")
    @Operation(summary = "按职位重核明细权限")
    public ApiResponse<ReportService.Detail> detail(@Valid @RequestBody ReportDTO input) {
        return service.detail(input);
    }

}
