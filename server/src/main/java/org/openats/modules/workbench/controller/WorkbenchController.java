package org.openats.modules.workbench.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.workbench.dto.WorkbenchQueryDTO;
import org.openats.modules.workbench.dto.WorkDeadlineDTO;
import org.openats.modules.workbench.service.WorkbenchService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘工作台")
@AuditedAction
@RequiredArgsConstructor
public class WorkbenchController {
    private final WorkbenchService service;

    @PostMapping("/workbench/queryPage")
    @Operation(summary = "查询本人或授权团队的工作台与日历")
    public ApiResponse<WorkbenchService.Page> queryPage(@Valid @RequestBody WorkbenchQueryDTO input) {
        return service.queryPage(input);
    }

    @PostMapping("/workbench/deadline")
    @PreAuthorize("@permission.has('workbench:remind')")
    @Operation(summary = "为团队当前在办事项设置或调整内部工作期限")
    public ApiResponse<Void> deadline(@Valid @RequestBody WorkDeadlineDTO input) {
        return service.deadline(input);
    }
}
