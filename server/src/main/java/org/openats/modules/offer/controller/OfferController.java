package org.openats.modules.offer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.offer.dto.*;
import org.openats.modules.offer.service.OfferService;
import org.openats.modules.offer.vo.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "录用草稿")
@AuditedAction
@RequiredArgsConstructor
public class OfferController {
    private final OfferService service;
    private final org.openats.modules.offer.service.OfferActionService actions;

    @PostMapping("/offer/queryPage")
    @PreAuthorize("@permission.has('offer:query')")
    @Operation(summary = "录用草稿列表")
    public ApiResponse<PageResult<OfferVO>> queryPage(@Valid @RequestBody OfferQueryDTO input) {
        return service.queryPage(input);
    }

    @GetMapping("/offer/detail/{id}")
    @PreAuthorize("@permission.has('offer:detail')")
    @Operation(summary = "录用草稿详情")
    public ApiResponse<OfferVO> detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/offer/create")
    @PreAuthorize("@permission.has('offer:create')")
    @Operation(summary = "创建录用草稿")
    public ApiResponse<OfferReceiptVO> create(@Valid @RequestBody OfferCreateDTO input) {
        return service.create(input);
    }

    @PostMapping("/offer/issue")
    @PreAuthorize("@permission.has('offer:issue')")
    @Operation(summary = "发放录用单")
    public ApiResponse<IssueReceiptVO> issue(@Valid @RequestBody OfferIssueDTO input) {
        return service.issue(input);
    }

    @PostMapping("/offer/respondOffline")
    @PreAuthorize("@permission.has('offer:respondOffline')")
    @Operation(summary = "登记线下答复")
    public ApiResponse<OfferActionVO> respondOffline(@Valid @RequestBody OfferRespondOfflineDTO input) {
        return actions.execute(input);
    }

    @PostMapping("/offer/reassign")
    @PreAuthorize("@permission.has('offer:reassign')")
    @Operation(summary = "改派释放事项")
    public ApiResponse<OfferActionVO> reassign(@Valid @RequestBody OfferReassignDTO input) {
        return actions.execute(input);
    }

    @PostMapping("/offer/confirmRelease")
    @PreAuthorize("@permission.has('offer:confirmRelease')")
    @Operation(summary = "核实释放名额")
    public ApiResponse<OfferActionVO> confirmRelease(@Valid @RequestBody OfferConfirmReleaseDTO input) {
        return actions.execute(input);
    }

    @PostMapping("/offer/confirmArrival")
    @PreAuthorize("@permission.has('offer:confirmArrival')")
    @Operation(summary = "核实到岗")
    public ApiResponse<OfferActionVO> confirmArrival(@Valid @RequestBody OfferConfirmArrivalDTO input) {
        return actions.execute(input);
    }
}
