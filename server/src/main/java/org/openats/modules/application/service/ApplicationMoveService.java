package org.openats.modules.application.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.VisitFacts;
import org.openats.modules.application.dto.AdvanceDTO;
import org.openats.modules.application.entity.RegistrationEntity;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.application.mapper.ScreenMapper;
import org.openats.modules.application.vo.BoardFlowVO;
import org.openats.modules.application.vo.RegistrationVO;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.openats.modules.application.service.ApplicationService.digest;

/** Ordinary advance and return commands share a single locked visit transition. */
@Service
@RequiredArgsConstructor
public class ApplicationMoveService {
    private final CurrentStaff identity;
    private final ApplicationAccess openings;
    private final ApplicationService applications;
    private final ApplicationMapper mapper;
    private final FlowMapper flows;
    private final VisitFacts facts;
    private final ScreenMapper screens;

    @Transactional
    public ApiResponse<RegistrationVO> advance(AdvanceDTO input) {
        return move(input, false);
    }

    @Transactional
    public ApiResponse<RegistrationVO> returnStage(AdvanceDTO input) {
        return move(input, true);
    }

    private ApiResponse<RegistrationVO> move(AdvanceDTO input, boolean returning) {
        Long opening = mapper.opening(input.getApplicationId());
        var scope = openings.applicationScope(opening, returning ? Operation.RETURN : Operation.ADVANCE);
        if (scope == null || scope.restricted() || returning && !identity.has("application:board")) return denied();
        List<VisitFacts.ReviewWaiver> waivers = input.getReviewWaivers() == null ? List.of() : input.getReviewWaivers();
        if (!waivers.isEmpty() && (returning || !identity.has("application:advance") || !scope.advance())) return denied();
        if (returning && input.getReasonCode() == null) return invalid("请核对退回访问、版本和原因");
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setActorId(scope.actorId());
        key.setAssignmentId(scope.assignmentId());
        key.setApplicationId(input.getApplicationId());
        key.setRequestId(input.getRequestId());
        var prior = mapper.advanceReceipt(key);
        // The current receipt binds the ordered core fields first, then the exact action and visit.
        String baseDigest = digest(input.getApplicationId(), input.getTargetStage(),
                input.getExpectedVersion(), input.getReason());
        key.setDigestVersion(2);
        key.setCommand(returning ? "RETURN" : "ADVANCE");
        key.setContentDigest(digest(2, key.getCommand(), baseDigest, input.getFlowVersion(), input.getVisitId(), input.getReasonCode()));
        if (!waivers.isEmpty()) {
            var itemDigests = waivers.stream().map(w -> digest(w.participationId(), w.version(), w.reason())).sorted().toList();
            key.setContentDigest(digest(key.getContentDigest(), "REVIEW_WAIVERS", String.join("", itemDigests)));
        }
        if (prior != null) return ApplicationService.replayStage(key, prior);
        var current = mapper.lockCurrent(scope, opening, input.getApplicationId());
        if (current == null || !input.getExpectedVersion().equals(current.getVersion()) || !applications.enabled(current.getFlowVersion()))
            return invalid("应聘阶段或版本已变化，请刷新看板");
        if (!input.getVisitId().equals(current.getVisitId()) || !input.getFlowVersion().equals(current.getFlowVersion()))
            return invalid("当前访问或流程版本已变化");
        var definition = new BoardDefinition(flows.byVersion(scope.companyId(), current.getFlowVersion()));
        var interviews = facts.interviews(scope.companyId(), List.of(current.getVisitId()));
        List<BoardFlowVO.Target> targets;
        if (!waivers.isEmpty()) {
            var required = interviews.waivable().getOrDefault(current.getVisitId(), List.of());
            if (!matchesMissingReviews(required, waivers)) return invalid("缺评记录已变化或不可豁免，请刷新看板");
            targets = definition.waiverTargets(current.getStage(), interviews, current.getVisitId());
        } else {
            targets = returning ? definition.returns(current.getStage(), interviews, current.getVisitId())
                    : definition.targets(current.getStage(), interviews, current.getVisitId());
        }
        if (!returning && definition.screening(current.getStage())
                && screens.blocked(current.getVisitId(),input.getApplicationId()))
            return invalid("请先完成当前材料的筛选复核并确认通过");
        var edge = targets.stream()
                .filter(t -> t.targetStage().equals(input.getTargetStage())).findFirst().orElse(null);
        if (edge == null) return invalid("当前访问不允许此推进路径");
        if (input.getReasonCode() == null) {
            if (edge.reasonRequired()) return invalid("请选择推进原因");
        } else {
            var option = edge.reasons().stream().filter(r -> r.code().equals(input.getReasonCode())).findFirst().orElse(null);
            if (option == null || option.needsNote() && (input.getReason() == null || input.getReason().isBlank())) return invalid("请核对推进原因和说明");
        }
        key.setSourceStage(current.getStage());
        key.setSourceVisitId(current.getVisitId());
        key.setFlowVersion(current.getFlowVersion());
        key.setStage(input.getTargetStage());
        key.setReasonCode(input.getReasonCode());
        key.setExitReason(input.getReason());
        key.setVersion(current.getVersion() + 1);
        if (mapper.advance(key, input.getExpectedVersion(), opening) != 1) return invalid("应聘阶段或版本已变化，请刷新看板");
        if (mapper.finishSource(key) != 1) throw new IllegalStateException("阶段访问已变化");
        key.setResultVisitId(mapper.startTarget(key, input.getReason()));
        if (key.getResultVisitId() == null || mapper.rememberAdvance(key) != 1)
            throw new IllegalStateException("阶段访问或回执写入不完整");
        if (!waivers.isEmpty()) facts.recordWaivers(scope.companyId(), scope.actorId(), input.getRequestId(), current.getVisitId(), waivers);
        return ApplicationService.receipt(key);
    }

    private static boolean matchesMissingReviews(List<VisitFacts.MissingReview> missing, List<VisitFacts.ReviewWaiver> waivers) {
        if (missing.size() != waivers.size()) return false;
        var versions = new java.util.HashMap<Long,Long>();
        missing.forEach(item -> versions.put(item.participationId(), item.version()));
        return waivers.stream().allMatch(item -> item.version().equals(versions.remove(item.participationId())));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
