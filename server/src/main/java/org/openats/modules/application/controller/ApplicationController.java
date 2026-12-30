package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.dto.BoardQueryDTO;
import org.openats.modules.application.dto.AdvanceDTO;
import org.openats.modules.application.vo.BoardCardVO;
import org.openats.modules.application.dto.ResumeQueryDTO;
import org.openats.modules.application.service.ApplicationBoardService;
import org.openats.modules.application.service.ApplicationMoveService;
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
    private final ApplicationBoardService board;
    private final ApplicationMoveService moves;

    private final org.openats.modules.application.service.IntakeService intake;

    @PostMapping("/application/intakeQueue/{id}")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "查询待核实投递")
    public ApiResponse<java.util.List<org.openats.modules.application.service.IntakeService.Pending>> intakeQueue(@PathVariable Long id) {
        return intake.queue(id);
    }

    @PostMapping("/application/resolveIntake")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "处理待核实投递")
    public ApiResponse<Void> resolveIntake(@Valid @RequestBody org.openats.modules.application.dto.IntakeDTO.Decision input) {
        return intake.resolve(input);
    }

    private final org.openats.modules.application.service.PortalService portal;

    @PostMapping("/application/portal/{id}")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "签发单份应聘本人访问码")
    public ApiResponse<String> issuePortal(@PathVariable("id") Long id) {
        return portal.issue(id);
    }

    private final org.openats.modules.application.service.ApplicationActionService actions;

    @PostMapping("/application/actionPreview")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary = "预览应聘办理影响")
    public ApiResponse<org.openats.modules.application.vo.ActionPreviewVO> actionPreview(
            @Valid @RequestBody org.openats.modules.application.dto.ActionPreviewDTO request) {
        return actions.actionPreview(request);
    }

    @PostMapping("/application/returnStage")
    @PreAuthorize("@permission.has('application:returnStage')")
    @Operation(summary = "按显式退回路径重新办理")
    public ApiResponse<RegistrationVO> returnStage(@Valid @RequestBody AdvanceDTO request) {
        return moves.returnStage(request);
    }

    @PostMapping("/application/boardFlows")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary = "看板可见流程与阶段")
    public ApiResponse<java.util.List<org.openats.modules.application.vo.BoardFlowVO>> boardFlows(
            @Valid @RequestBody org.openats.modules.application.dto.BoardFlowsDTO request) {
        return board.boardFlows(request);
    }

    @PostMapping("/application/queryPage")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary = "招聘看板")
    public ApiResponse<PageResult<BoardCardVO>> queryPage(@Valid @RequestBody BoardQueryDTO request) {
        return board.queryPage(request);
    }

    @PostMapping("/application/advance")
    @PreAuthorize("@permission.has('application:advance')")
    @Operation(summary = "推进应聘")
    public ApiResponse<RegistrationVO> advance(@Valid @RequestBody AdvanceDTO request) {
        return moves.advance(request);
    }

    @PostMapping("/application/upload")
    @PreAuthorize("@permission.has('application:register')")
    @Operation(summary = "暂存本岗 PDF 简历")
    public ApiResponse<java.util.Map<String, String>> upload(@Valid @RequestBody org.openats.modules.application.dto.ResumeUploadDTO input) {
        return service.upload(input);
    }

    @GetMapping("/application/preview/{id}")
    @PreAuthorize("@permission.has('application:preview')")
    @Operation(summary = "预览简历原件文本")
    public ApiResponse<String> preview(@PathVariable Long id) {
        return service.original(id, false);
    }

    @GetMapping("/application/download/{id}")
    @PreAuthorize("@permission.has('application:download')")
    @Operation(summary = "下载简历原件")
    public ApiResponse<String> download(@PathVariable Long id) {
        return service.original(id, true);
    }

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

    @PostMapping("/application/eliminate")
    @PreAuthorize("@permission.has('application:eliminate')")
    @Operation(summary = "淘汰应聘")
    public ApiResponse<RegistrationVO> eliminate(
            @Valid @RequestBody org.openats.modules.application.dto.EliminateDTO request) {
        return actions.eliminate(request);
    }

    @PostMapping("/application/pause")
    @PreAuthorize("@permission.has('application:pause')")
    @Operation(summary = "暂停当前应聘")
    public ApiResponse<RegistrationVO> pause(
            @Valid @RequestBody org.openats.modules.application.dto.PauseDTO request) {
        return actions.pause(request);
    }

    @PostMapping("/application/resume")
    @PreAuthorize("@permission.has('application:resume')")
    @Operation(summary = "凭依据解除本次暂停")
    public ApiResponse<RegistrationVO> resume(
            @Valid @RequestBody org.openats.modules.application.dto.ResumeDTO request) {
        return actions.resume(request);
    }

    @PostMapping("/application/withdraw")
    @PreAuthorize("@permission.has('application:withdraw')")
    @Operation(summary = "登记本人撤回意向")
    public ApiResponse<RegistrationVO> withdraw(
            @Valid @RequestBody org.openats.modules.application.dto.WithdrawDTO request) {
        return actions.withdraw(request);
    }

    @PostMapping("/application/reactivate")
    @PreAuthorize("@permission.has('application:reactivate')")
    @Operation(summary = "核实意向后激活应聘")
    public ApiResponse<RegistrationVO> reactivate(
            @Valid @RequestBody org.openats.modules.application.dto.ReactivateDTO request) {
        return actions.reactivate(request);
    }
}
