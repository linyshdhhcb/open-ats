package org.openats.modules.workbench.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.workbench.dto.WorkReminderDTO;
import org.openats.modules.workbench.service.ReminderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘工作台")
@AuditedAction
@RequiredArgsConstructor
public class ReminderController {
    private final ReminderService reminders;

    @PostMapping("/workbench/remind")
    @Operation(summary = "向当前经办人发送站内催办")
    @PreAuthorize("@permission.has('workbench:remind')")
    public ApiResponse<String> remind(@Valid @RequestBody WorkReminderDTO input) {
        return reminders.remind(input);
    }
}
