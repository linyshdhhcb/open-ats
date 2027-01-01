package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ContactReviewDTO.*;
import org.openats.modules.application.service.ContactReviewService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ContactReviewController {
    private final ContactReviewService service;

    @PostMapping("/application/contact/start")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary="登记人工改绑复核")
    public ApiResponse<String> start(@Valid @RequestBody Start input) { return service.start(input); }

    @PostMapping("/privacy/contact/queue")
    @PreAuthorize("@permission.has('privacy:review')")
    @Operation(summary="待独立复核的改绑申请")
    public ApiResponse<List<ContactReviewService.Pending>> queue(@Valid @RequestBody ListInput input) { return service.queue(input); }

    @PostMapping("/privacy/contact/decide")
    @PreAuthorize("@permission.has('privacy:review')")
    @Operation(summary="独立复核改绑申请")
    public ApiResponse<Void> decide(@Valid @RequestBody Decision input) { return service.decide(input); }

    @PostMapping("/portal/recover")
    @NoNeedLogin
    @Operation(summary="复核后验证新邮箱")
    public ApiResponse<String> claim(@Valid @RequestBody Claim input,HttpServletRequest request) {
        return service.claim(input,request.getRemoteAddr());
    }
}
