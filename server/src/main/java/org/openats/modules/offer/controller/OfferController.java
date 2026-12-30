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
    private final org.openats.modules.offer.service.OfferReviewService reviews;

    private final org.openats.modules.offer.service.JoiningService joining;
    private final org.openats.modules.offer.service.HandoffService handoffs;

    @PostMapping("/offer/handoff")
    @PreAuthorize("@permission.has('offer:confirmArrival')")
    @Operation(summary = "入职人工交接、受控导出、逐行核实回填")
    public ApiResponse<?> handoff(@Valid @RequestBody HandoffDTO input) {
        return handoffs.handle(input);
    }

    @PostMapping("/offer/joining")
    @PreAuthorize("@permission.has('offer:confirmArrival')")
    @Operation(summary = "入职计划与资料核验")
    public ApiResponse<?> joining(@Valid @RequestBody org.openats.modules.application.api.Joining.Command input) {
        return joining.handle(input);
    }

    private final org.openats.modules.offer.service.OfferLifecycleService lifecycle;

    @PostMapping("/offer/followup")
    @PreAuthorize("@permission.has('offer:issue')")
    @Operation(summary = "办理发放后更正、通知、重发或撤回")
    public ApiResponse<?> followup(@Valid @RequestBody OfferFollowupDTO input) {
        return lifecycle.handle(input,false);
    }

    @PostMapping("/offer/settle")
    @PreAuthorize("@permission.has('offer:confirmRelease')")
    @Operation(summary = "核实失效并释放原占用")
    public ApiResponse<?> settle(@Valid @RequestBody OfferFollowupDTO input) {
        return lifecycle.handle(input,true);
    }

    @PostMapping("/offer/decide")
    @PreAuthorize("@permission.has('offer:review')")
    @Operation(summary = "办理本人录用审批")
    public ApiResponse<?> decide(@Valid @RequestBody OfferDecisionDTO input) {
        return reviews.decide(input);
    }

    @GetMapping("/offer/reviewOptions/{id}")
    @PreAuthorize("@permission.has('offer:issue')")
    @Operation(summary = "核对送审资格")
    public ApiResponse<?> reviewOptions(@PathVariable Long id) {
        return reviews.options(id);
    }

    @PostMapping("/offer/submitReview")
    @PreAuthorize("@permission.has('offer:issue')")
    @Operation(summary = "录用送审或改派")
    public ApiResponse<?> submitReview(@Valid @RequestBody OfferSubmitDTO input) {
        return reviews.submit(input);
    }

    @GetMapping("/offer/review/{id}/{round}/{version}")
    @PreAuthorize("@permission.has('offer:review')")
    @Operation(summary = "本人录用审批详情")
    public ApiResponse<?> reviewDetail(@PathVariable Long id, @PathVariable Integer round, @PathVariable Long version) {
        return reviews.detail(id,round,version);
    }

    @GetMapping("/offer/myReviews/{company}")
    @PreAuthorize("@permission.has('offer:review')")
    @Operation(summary = "本人录用审批")
    public ApiResponse<?> myReviews(@PathVariable Long company) {
        return reviews.mine(company);
    }

    private final org.openats.modules.offer.service.OfferCatalog catalog;

    @GetMapping("/offer/config/{company}")
    @PreAuthorize("@permission.has('opening:templateQuery')")
    @Operation(summary = "查询录用配置")
    public ApiResponse<java.util.List<OfferConfigDTO>> config(@PathVariable Long company) {
        return catalog.catalog(company,true);
    }

    @PostMapping("/offer/config")
    @PreAuthorize("@permission.has('opening:templateSave')")
    @Operation(summary = "发布录用配置")
    public ApiResponse<Integer> publish(@Valid @RequestBody OfferConfigDTO input) {
        return catalog.publish(input);
    }

    @GetMapping("/offer/catalog/{company}")
    @PreAuthorize("@permission.has('offer:create')")
    @Operation(summary = "查询拟稿可用配置")
    public ApiResponse<java.util.List<OfferConfigDTO>> catalog(@PathVariable Long company) {
        return catalog.catalog(company,false);
    }

    @GetMapping("/offer/history/{id}")
    @PreAuthorize("@permission.has('offer:detail')")
    @Operation(summary = "查看录用版本")
    public ApiResponse<?> history(@PathVariable Long id) {
        return service.history(id);
    }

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
