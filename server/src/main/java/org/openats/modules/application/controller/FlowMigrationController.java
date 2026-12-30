package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.FlowMigrationDTO;
import org.openats.modules.application.service.FlowMigrationService;
import org.openats.modules.application.vo.FlowMigrationVO.Preview;
import org.openats.modules.application.vo.FlowMigrationVO.Receipt;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "在途流程迁移")
@AuditedAction
@RequiredArgsConstructor
public class FlowMigrationController {
    private final FlowMigrationService service;

    @PostMapping("/application/migration/preview")
    @PreAuthorize("@permission.has('application:migrate')")
    @Operation(summary = "预览本岗在途应聘的等价阶段映射")
    public ApiResponse<Preview> preview(@Valid @RequestBody FlowMigrationDTO.Preview input) {
        return service.preview(input, false);
    }

    @PostMapping("/application/migration/execute")
    @PreAuthorize("@permission.has('application:migrateExecute')")
    @Operation(summary = "确认本岗在途应聘迁移")
    public ApiResponse<List<Receipt>> execute(@Valid @RequestBody FlowMigrationDTO.Command input) {
        return service.execute(input, false);
    }

    @PostMapping("/application/migration/revertPreview")
    @PreAuthorize("@permission.has('application:migrateRevert')")
    @Operation(summary = "核对迁移后变更和回退条件")
    public ApiResponse<Preview> revertPreview(@Valid @RequestBody FlowMigrationDTO.Preview input) {
        return service.preview(input, true);
    }

    @PostMapping("/application/migration/revert")
    @PreAuthorize("@permission.has('application:migrateRevert')")
    @Operation(summary = "以新访问补偿本岗流程迁移")
    public ApiResponse<List<Receipt>> revert(@Valid @RequestBody FlowMigrationDTO.Command input) {
        return service.execute(input, true);
    }
}
