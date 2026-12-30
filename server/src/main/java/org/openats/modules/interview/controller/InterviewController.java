package org.openats.modules.interview.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.interview.dto.*;
import org.openats.modules.interview.service.InterviewService;
import org.openats.modules.interview.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "线下面试")
@AuditedAction
@RequiredArgsConstructor
public class InterviewController {
    private final InterviewService service;

    @PostMapping("/interview/queryPage")
    @PreAuthorize("@permission.has('interview:query')")
    @Operation(summary = "面试日程")
    public ApiResponse<PageResult<InterviewVO>> queryPage(@Valid @RequestBody InterviewQueryDTO input) {
        return service.queryPage(input);
    }

    @PostMapping("/interview/schedule")
    @PreAuthorize("@permission.has('interview:schedule')")
    @Operation(summary = "安排线下面试")
    public ApiResponse<InterviewReceiptVO> schedule(@Valid @RequestBody ScheduleDTO input) {
        return service.schedule(input);
    }

    @PostMapping("/interview/arrangement")
    @PreAuthorize("@permission.has('interview:schedule')")
    @Operation(summary = "调整或取消单轮面试")
    public ApiResponse<Long> arrangement(@Valid @RequestBody ArrangementDTO input) {
        return service.arrangement(input);
    }

    public record SummaryQuery(@jakarta.validation.constraints.Positive @jakarta.validation.constraints.NotNull Long interviewId) {}

    @PostMapping("/interview/reviewSummary")
    @PreAuthorize("@permission.has('interview:query')")
    @Operation(summary = "查看本场面评汇总")
    public ApiResponse<ReviewSummaryVO> reviewSummary(@Valid @RequestBody SummaryQuery query) {
        return service.reviewSummary(query.interviewId());
    }

    @PostMapping("/interview/result")
    @PreAuthorize("@permission.has('interview:result')")
    @Operation(summary = "登记出席或本人评价")
    public ApiResponse<InterviewReceiptVO> result(@Valid @RequestBody InterviewResultDTO input) {
        return service.result(input);
    }
}
