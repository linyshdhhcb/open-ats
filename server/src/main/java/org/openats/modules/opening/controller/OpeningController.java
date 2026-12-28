package org.openats.modules.opening.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.service.OpeningService;
import org.openats.modules.opening.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘职位")
@AuditedAction
@RequiredArgsConstructor
public class OpeningController {
    private final OpeningService service;
    private final org.openats.modules.opening.service.SeatService seats;
    private final org.openats.modules.opening.service.JdService jd;

    @PostMapping("/opening/queryPage")
    @PreAuthorize("@permission.has('opening:query')")
    @Operation(summary = "查询招聘职位")
    public ApiResponse<PageResult<OpeningVO>> queryPage(@Valid @RequestBody OpeningQueryDTO request) {
        return service.queryPage(request);
    }

    @GetMapping("/opening/detail/{id}")
    @PreAuthorize("@permission.has('opening:query')")
    @Operation(summary = "招聘职位详情")
    public ApiResponse<OpeningVO> detail(@PathVariable("id") Long id) {
        return service.detail(id);
    }

    @PostMapping("/opening/freezeSeat")
    @PreAuthorize("@permission.has('opening:freezeSeat')")
    @Operation(summary = "冻结指定名额")
    public ApiResponse<SeatReceiptVO> freezeSeat(@Valid @RequestBody FreezeSeatDTO input) {
        return seats.freezeSeat(input);
    }

    @PostMapping("/opening/unfreezeSeat")
    @PreAuthorize("@permission.has('opening:unfreezeSeat')")
    @Operation(summary = "解除本次名额冻结")
    public ApiResponse<SeatReceiptVO> unfreezeSeat(@Valid @RequestBody FreezeSeatDTO input) {
        return seats.unfreezeSeat(input);
    }

    @PostMapping("/opening/ackFullNotice")
    @PreAuthorize("@permission.has('opening:close')")
    @Operation(summary = "满额后暂不关岗")
    public ApiResponse<SeatReceiptVO> ackFullNotice(@Valid @RequestBody AckFullNoticeDTO input) {
        return seats.ackFullNotice(input);
    }

    @PostMapping("/opening/create")
    @PreAuthorize("@permission.has('opening:create')")
    @Operation(summary = "创建招聘职位")
    public ApiResponse<OpeningReceiptVO> create(@Valid @RequestBody OpeningCreateDTO request) {
        return service.create(request);
    }

    @PostMapping("/opening/reassign")
    @PreAuthorize("@permission.has('opening:reassign')")
    @Operation(summary = "改派招聘职位")
    public ApiResponse<OpeningReceiptVO> reassign(@Valid @RequestBody OpeningReassignDTO request) {
        return service.reassign(request);
    }
    @PostMapping("/opening/changePreview")
    @PreAuthorize("@permission.has('opening:changePreview')")
    @Operation(summary = "预览职位权限变更")
    public ApiResponse<OpeningPreviewVO> changePreview(@Valid @RequestBody OpeningPreviewDTO request) {
        return service.changePreview(request);
    }
    @PostMapping("/opening/setConfidentiality")
    @PreAuthorize("@permission.has('opening:setConfidentiality')")
    @Operation(summary = "修改职位保密范围")
    public ApiResponse<OpeningReceiptVO> setConfidentiality(@Valid @RequestBody OpeningChangeDTO request) {
        return service.setConfidentiality(request);
    }
    @PostMapping("/opening/stopIntake")
    @PreAuthorize("@permission.has('opening:stopIntake')")
    @Operation(summary = "停止收件")
    public ApiResponse<OpeningReceiptVO> stopIntake(@Valid @RequestBody OpeningChangeDTO request) {
        return service.stopIntake(request);
    }
    @PostMapping("/opening/resumeIntake")
    @PreAuthorize("@permission.has('opening:resumeIntake')")
    @Operation(summary = "恢复收件")
    public ApiResponse<OpeningReceiptVO> resumeIntake(@Valid @RequestBody OpeningChangeDTO request) {
        return service.resumeIntake(request);
    }

    @PostMapping("/opening/templatePage")
    @PreAuthorize("@permission.has('opening:templateQuery')")
    @Operation(summary = "查询职位说明模板")
    public ApiResponse<PageResult<TemplateVO>> templatePage(@Valid @RequestBody TemplateQueryDTO request) {
        return jd.templatePage(request);
    }

    @PostMapping("/opening/saveTemplate")
    @PreAuthorize("@permission.has('opening:templateSave')")
    @Operation(summary = "新增职位说明模板版本")
    public ApiResponse<TemplateReceiptVO> saveTemplate(@Valid @RequestBody SaveTemplateDTO request) {
        return jd.saveTemplate(request);
    }

    @PostMapping("/opening/reviseJD")
    @PreAuthorize("@permission.has('opening:reviseJD')")
    @Operation(summary = "修订职位说明")
    public ApiResponse<JdReceiptVO> reviseJD(@Valid @RequestBody ReviseJdDTO request) {
        return jd.reviseJD(request);
    }

    @PostMapping("/opening/bindFlow")
    @PreAuthorize("@permission.has('opening:bindFlow')")
    @Operation(summary = "绑定职位流程版本")
    public ApiResponse<OpeningReceiptVO> bindFlow(@Valid @RequestBody BindFlowDTO request) {
        return service.bindFlow(request);
    }
}
