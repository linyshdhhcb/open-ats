package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ReferralDTO;
import org.openats.modules.application.service.ReferralService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "员工内推")
@AuditedAction
@RequiredArgsConstructor
public class ReferralController {
    private final ReferralService service;

    @PostMapping("/application/referral/home")
    @PreAuthorize("@permission.has('referral:submit')")
    @Operation(summary = "可推荐职位及本人进度")
    public ApiResponse<ReferralService.Home> home() {
        return service.home();
    }

    @PostMapping("/application/referral/submit")
    @PreAuthorize("@permission.has('referral:submit')")
    @Operation(summary = "登录员工提交推荐")
    public ApiResponse<Long> submit(@Valid @RequestBody ReferralDTO.Lead input) {
        return service.submit(input);
    }

    @PostMapping("/application/referral/queue")
    @PreAuthorize("@permission.has('referral:submit')")
    @Operation(summary = "按分工与专属权限过滤办理队列")
    public ApiResponse<java.util.List<ReferralService.Work>> queue() {
        return service.queue();
    }

    @PostMapping("/application/referral/verify")
    @PreAuthorize("@permission.has('referral:verify')")
    @Operation(summary = "负责人核实意向")
    public ApiResponse<Void> verify(@Valid @RequestBody ReferralDTO.Verify input) {
        return service.verify(input);
    }

    @PostMapping("/application/referral/decide")
    @PreAuthorize("@permission.has('referral:decide')")
    @Operation(summary = "非经办人裁定撞单")
    public ApiResponse<Void> decide(@Valid @RequestBody ReferralDTO.Decision input) {
        return service.decide(input);
    }

    @PostMapping("/application/referral/reward")
    @PreAuthorize("@permission.has('referral:finance')")
    @Operation(summary = "核实到岗与奖励凭据")
    public ApiResponse<Void> reward(@Valid @RequestBody ReferralDTO.Reward input) {
        return service.reward(input);
    }

}
