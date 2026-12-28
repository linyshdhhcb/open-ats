package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.TalentDTO;
import org.openats.modules.application.service.TalentService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "人才库")
@AuditedAction
@RequiredArgsConstructor
public class TalentController {
    private final TalentService service;

    @PostMapping("/application/talent/list")
    @PreAuthorize("@permission.has('application:query')")
    @Operation(summary = "本人及获分享的储备摘要")
    public ApiResponse<java.util.List<TalentService.Card>> list(@Valid @RequestBody TalentDTO.Query input) {
        return service.list(input);
    }

    @PostMapping("/application/talent/detail")
    @PreAuthorize("@permission.has('application:query')")
    @Operation(summary = "按当前授权读取单份材料")
    public ApiResponse<TalentService.Detail> detail(@Valid @RequestBody TalentDTO.Key input) {
        return service.detail(input);
    }

    @PostMapping("/application/talent/add")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "核对本人授权并入私库")
    public ApiResponse<Void> add(@Valid @RequestBody TalentDTO.Labels input) {
        return service.add(input);
    }

    @PostMapping("/application/talent/classify")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "维护本人私库标签")
    public ApiResponse<Void> classify(@Valid @RequestBody TalentDTO.Labels input) {
        return service.classify(input);
    }

    @PostMapping("/application/talent/favorite")
    @PreAuthorize("@permission.has('application:query')")
    @Operation(summary = "本人收藏获权材料")
    public ApiResponse<Void> favorite(@Valid @RequestBody TalentDTO.Star input) {
        return service.favorite(input);
    }

    @PostMapping("/application/talent/share")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "限期只读共享")
    public ApiResponse<Void> share(@Valid @RequestBody TalentDTO.ShareInput input) {
        return service.share(input);
    }

    @PostMapping("/application/talent/unshare")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "撤销单人共享")
    public ApiResponse<Void> unshare(@Valid @RequestBody TalentDTO.Remove input) {
        return service.unshare(input);
    }

    @PostMapping("/application/talent/download")
    @PreAuthorize("@permission.has('application:download')")
    @Operation(summary = "联合校验共享和原件下载权限")
    public ApiResponse<String> download(@Valid @RequestBody TalentDTO.Key input) {
        return service.download(input);
    }

    @PostMapping("/application/talent/invite")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "建立限期联系计划")
    public ApiResponse<Void> invite(@Valid @RequestBody TalentDTO.Plan input) {
        return service.invite(input);
    }

    @PostMapping("/application/talent/verify")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "核实当次岗位意向")
    public ApiResponse<Void> verify(@Valid @RequestBody TalentDTO.Verify input) {
        return service.verify(input);
    }

    @PostMapping("/application/talent/convert")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "已核实的储备转应聘")
    public ApiResponse<Long> convert(@Valid @RequestBody TalentDTO.Convert input) {
        return service.convert(input);
    }

}
