package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.FormDTO.*;
import org.openats.modules.application.service.FormService;
import org.openats.modules.application.service.FormService.*;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘表单")
@AuditedAction
@RequiredArgsConstructor
public class FormController {
    private final FormService service;

    @PostMapping("/application/forms/history")
    @PreAuthorize("@permission.has('application:formRead')")
    @Operation(summary = "查看招聘表单历史")
    public ApiResponse<List<Revision>> history(@Valid @RequestBody History input) {
        return service.history(input);
    }

    @PostMapping("/application/forms/save")
    @PreAuthorize("@permission.has('application:formEdit')")
    @Operation(summary = "新增表单草稿")
    public ApiResponse<Receipt> save(@Valid @RequestBody Save input) {
        return service.save(input);
    }

    @PostMapping("/application/forms/publish")
    @PreAuthorize("@permission.has('application:formPublish')")
    @Operation(summary = "发布招聘表单")
    public ApiResponse<Receipt> publish(@Valid @RequestBody Publish input) {
        return service.publish(input);
    }
}
