package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.dto.ResumeQueryDTO;
import org.openats.modules.application.service.ApplicationService;
import org.openats.modules.application.vo.ApplicationVO;
import org.openats.modules.application.vo.RegistrationVO;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "应聘管理")
@AuditedAction
@RequiredArgsConstructor
public class ApplicationController {
    private final ApplicationService service;

    @PostMapping("/application/register")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "手录应聘")
    public ApiResponse<RegistrationVO> register(@Valid @RequestBody RegisterDTO request) {
        return service.register(request);
    }

    @PostMapping("/application/resumes")
    @PreAuthorize("@permission.has('application:query')")
    @Operation(summary = "按岗简历列表")
    public ApiResponse<PageResult<ApplicationVO>> resumes(@Valid @RequestBody ResumeQueryDTO request) {
        return service.resumes(request);
    }

    @GetMapping("/application/detail/{id}")
    @PreAuthorize("@permission.has('application:query')")
    @Operation(summary = "应聘详情")
    public ApiResponse<ApplicationVO> detail(@PathVariable("id") Long id) {
        return service.detail(id);
    }
}
