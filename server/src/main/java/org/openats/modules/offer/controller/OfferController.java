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
}
