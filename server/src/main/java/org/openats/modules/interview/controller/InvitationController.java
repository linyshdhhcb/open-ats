package org.openats.modules.interview.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.interview.dto.InvitationDTO;
import org.openats.modules.interview.service.InvitationService;
import org.openats.modules.interview.vo.InvitationVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "批量面试邀约")
@AuditedAction
@RequiredArgsConstructor
public class InvitationController {
    private final InvitationService service;

    @PostMapping("/interview/invitation/preview")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "预览面试邀约及排除原因")
    public ApiResponse<InvitationVO.Preview> preview(@Valid @RequestBody InvitationDTO.Preview input) {
        return service.preview(input);
    }

    @PostMapping("/interview/invitation/submit")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "确认面试邀约批次")
    public ApiResponse<InvitationVO.Batch> submit(@Valid @RequestBody InvitationDTO.Submit input) {
        return service.submit(input);
    }

    @PostMapping("/interview/invitation/detail")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "查看本人发起的邀约批次")
    public ApiResponse<InvitationVO.Batch> detail(@Valid @RequestBody InvitationDTO.Detail input) {
        return service.detail(input);
    }

    @PostMapping("/interview/invitation/queryPage")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "分页查询本人发起的邀约批次")
    public ApiResponse<InvitationVO.Page> queryPage(@Valid @RequestBody InvitationDTO.Query input) {
        return service.queryPage(input);
    }

    @PostMapping("/interview/invitation/retry")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "重试明确失败的面试邀约")
    public ApiResponse<InvitationVO.Batch> retry(@Valid @RequestBody InvitationDTO.Retry input) {
        return service.retry(input);
    }

    @PostMapping("/interview/invitation/bounce")
    @PreAuthorize("@permission.has('interview:invite')")
    @Operation(summary = "按尝试号登记已核实的退信")
    public ApiResponse<InvitationVO.Batch> bounce(@Valid @RequestBody InvitationDTO.Bounce input) {
        return service.bounce(input);
    }
}
