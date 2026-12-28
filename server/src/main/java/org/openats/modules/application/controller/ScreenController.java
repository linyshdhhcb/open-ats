package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ScreenDTO;
import org.openats.modules.application.service.ScreenService;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "简历筛选")
@AuditedAction
@RequiredArgsConstructor
public class ScreenController {
    private final ScreenService service;

    @PostMapping("/application/screen/panel/{id}")
    @PreAuthorize("@permission.has('application:advance')")
    @Operation(summary = "筛选轮次")
    public ApiResponse<ScreenService.Panel> panel(@PathVariable Long id) {
        return service.panel(id);
    }

    @PostMapping("/application/screen/dispatch")
    @PreAuthorize("@permission.has('application:advance')")
    @Operation(summary = "派发或改派评估")
    public ApiResponse<Void> dispatch(@Valid @RequestBody ScreenDTO.Dispatch input) {
        return service.dispatch(input);
    }

    @PostMapping("/application/screen/mine")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary = "本人评估待办")
    public ApiResponse<java.util.List<ScreenService.Work>> mine() {
        return service.mine();
    }

    @PostMapping("/application/screen/rate")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary = "暂存或提交评分")
    public ApiResponse<Void> rate(@Valid @RequestBody ScreenDTO.Rating input) {
        return service.rate(input);
    }

    @PostMapping("/application/screen/review")
    @PreAuthorize("@permission.has('application:advance')")
    @Operation(summary = "复核筛选结论")
    public ApiResponse<Void> review(@Valid @RequestBody ScreenDTO.Review input) {
        return service.review(input);
    }
}
