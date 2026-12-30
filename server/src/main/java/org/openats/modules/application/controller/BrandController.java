package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.BrandDTO;
import org.openats.modules.application.service.BrandService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@AuditedAction
@RequiredArgsConstructor
public class BrandController {
    private final BrandService service;

    @PostMapping("/application/brand/read")
    @PreAuthorize("@permission.has('application:brand')")
    @Operation(summary="读取官网品牌")
    public ApiResponse<BrandService.Snapshot> read(@Valid @RequestBody BrandDTO input) {
        return service.read(input.companyId());
    }

    @PostMapping("/application/brand/publish")
    @PreAuthorize("@permission.has('application:brand')")
    @Operation(summary="发布官网品牌")
    public ApiResponse<String> publish(@Valid @RequestBody BrandDTO.Publish input) {
        return service.publish(input);
    }
}
