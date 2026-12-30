package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PrivacyDTO;
import org.openats.modules.application.service.PrivacyService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name="隐私请求")
@AuditedAction
@RequiredArgsConstructor
public class PrivacyController {
    private final PrivacyService service;

    @PostMapping("/privacy/query")
    @PreAuthorize("@permission.has('privacy:query')")
    @Operation(summary="按本人和完整授权过滤工单与脱敏轨迹")
    public ApiResponse<?> query(@Valid @RequestBody PrivacyDTO.Query input) {
        return service.query(input);
    }

    @PostMapping("/privacy/targets")
    @PreAuthorize("@permission.has('privacy:register')")
    @Operation(summary="只返回本部门核验可用的目标编号")
    public ApiResponse<?> targets(@Valid @RequestBody PrivacyDTO.Search input) {
        return service.targets(input);
    }

    @PostMapping("/privacy/register")
    @PreAuthorize("@permission.has('privacy:register')")
    @Operation(summary="按单个核实范围登记，未核验只记录请求")
    public ApiResponse<?> register(@Valid @RequestBody PrivacyDTO.Registration input) {
        return service.register(input);
    }

    @PostMapping("/privacy/verify")
    @PreAuthorize("@permission.has('privacy:register')")
    @Operation(summary="本案登记人按范围补证及核验")
    public ApiResponse<?> verify(@Valid @RequestBody PrivacyDTO.Verification input) {
        return service.change(input,"VERIFY");
    }

    @PostMapping("/privacy/assign")
    @PreAuthorize("@permission.has('privacy:assign')")
    @Operation(summary="专项主管分配给仍有核准范围的经办人")
    public ApiResponse<?> assign(@Valid @RequestBody PrivacyDTO.Assignment input) {
        return service.change(input,"ASSIGN");
    }

    @PostMapping("/privacy/review")
    @PreAuthorize("@permission.has('privacy:review')")
    @Operation(summary="仅本案专项受派人审核并记录处理依据")
    public ApiResponse<?> review(@Valid @RequestBody PrivacyDTO.Decision input) {
        return service.change(input,"REVIEW");
    }

    @PostMapping("/privacy/execute")
    @PreAuthorize("@permission.has('privacy:execute')")
    @Operation(summary="受派人执行已批准的单个对象命令")
    public ApiResponse<?> execute(@Valid @RequestBody PrivacyDTO.Execution input) {
        return service.change(input,"EXECUTE");
    }

    @PostMapping("/privacy/download")
    @PreAuthorize("@permission.has('privacy:download')")
    @Operation(summary="专人核对接收人、授权、期限和材料版本再交付")
    public ApiResponse<?> download(@Valid @RequestBody PrivacyDTO.Download input) {
        return service.change(input,"DOWNLOAD");
    }

    @PostMapping("/privacy/policy")
    @PreAuthorize("@permission.has('privacy:policy')")
    @Operation(summary="全公司专项分工按用途与结果维护留存规则")
    public ApiResponse<?> policy(@Valid @RequestBody PrivacyDTO.Policy input) {
        return service.policy(input);
    }
}
