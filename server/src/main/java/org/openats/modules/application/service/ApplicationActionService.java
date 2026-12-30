package org.openats.modules.application.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.VisitFacts;
import org.openats.modules.application.dto.*;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.entity.RegistrationEntity;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.application.vo.ActionPreviewVO;
import org.openats.modules.application.vo.RegistrationVO;
import org.openats.modules.opening.api.ApplicationAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApplicationActionService {
    private final CurrentStaff identity;
    private final ApplicationService service;
    private final ApplicationMapper mapper;
    private final FlowMapper flows;
    private final ApplicationAccess openings;
    private final VisitFacts facts;
    private final PauseService pauses;
    private final org.openats.modules.application.mapper.PortalMapper portal;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<ActionPreviewVO> actionPreview(ActionPreviewDTO input) {
        Long opening = mapper.opening(input.getApplicationId());
        var scope = openings.applicationScope(opening, ApplicationAccess.Operation.BOARD);
        var action = Operation.valueOf(input.getAction());
        if (!permitted(scope, action)) return denied();
        var row = mapper.detail(scope, opening, input.getApplicationId());
        if (row == null || !service.enabled(row.getFlowVersion())) return denied();
        if (!matches(row, input, action)) return invalid("当前访问或版本已变化，请刷新看板");
        var definition = new BoardDefinition(flows.byVersion(scope.companyId(), row.getFlowVersion()));
        return ApiResponse.ok(preview(scope, row, action, definition));
    }

    private boolean permitted(Scope scope, Operation action) {
        if (scope == null || scope.restricted()) return false;
        return switch (action) {
            case PAUSE -> identity.has("application:pause") && scope.actions().contains("APPLICATION_PAUSE");
            case RESUME -> identity.has("application:resume") && scope.actions().contains("APPLICATION_RESUME");
            case RETURN -> identity.has("application:returnStage") && scope.actions().contains("APPLICATION_RETURN_STAGE");
            case ELIMINATE -> identity.has("application:eliminate") && scope.actions().contains("APPLICATION_ELIMINATE");
            case WITHDRAW -> identity.has("application:withdraw") && scope.actions().contains("APPLICATION_WITHDRAW");
            case REACTIVATE -> identity.has("application:reactivate") && scope.actions().contains("APPLICATION_REACTIVATE");
            default -> false;
        };
    }

    private static boolean matches(ApplicationEntity row, StageVisitDTO input, Operation action) {
        Long visit = action == Operation.REACTIVATE ? row.getTerminalVisitId() : row.getVisitId();
        return input.getVisitId().equals(visit) && input.getExpectedVersion().equals(row.getVersion())
                && input.getFlowVersion().equals(row.getFlowVersion());
    }

    private ActionPreviewVO preview(Scope scope, ApplicationEntity row, Operation action, BoardDefinition definition) {
        if (row.isClosedPeriod()) {
            boolean allowed = (action == Operation.RESUME || action == Operation.WITHDRAW || action == Operation.ELIMINATE)
                    && openings.continues(scope.companyId(), row.getOpeningId(), "APPLICATION",
                            row.getApplicationId(), scope.assignmentId());
            if (allowed && row.getPauseId() != null)
                allowed = openings.continues(scope.companyId(), row.getOpeningId(), "PAUSE", row.getPauseId(), scope.assignmentId());
            if (!allowed) return new ActionPreviewVO(false, List.of("原轮次已关岗，请先核实续办范围及责任人"),
                    List.of(), List.of(), List.of(), false);
        }
        if (action == Operation.PAUSE || action == Operation.RESUME)
            return pauses.preview(scope, row, action, definition);
        var blockers = new java.util.ArrayList<String>();
        if (row.getPauseId() != null && action != Operation.WITHDRAW) blockers.add("请先解除本次暂停");
        if (action == Operation.REACTIVATE) {
            var options = definition.activationTargets(row.getTerminalSourceStage());
            if (options.isEmpty() || !"ELIMINATED".equals(row.getStage()) || row.getVisitId() != null)
                blockers.add("仅允许从上次淘汰记录重新激活");
            if (!scope.accepting()) blockers.add("职位未开放收件，请先核对职位状态");
            if (mapper.otherActive(scope.companyId(), row.getOpeningId(), row.getCandidateId(), row.getApplicationId()))
                blockers.add("同一候选人在本职位已有在办应聘");
            return new ActionPreviewVO(blockers.isEmpty(), blockers, List.of(), options, List.of(), false);
        }
        boolean commitment = "WAIT_RESPONSE".equals(row.getStage()) || "PENDING_ARRIVAL".equals(row.getStage());
        if (action == Operation.WITHDRAW && commitment) {
            if (row.isWithdrawalPending()) blockers.add("已登记本人撤回，正在核实");
            return new ActionPreviewVO(blockers.isEmpty(), blockers, List.of("保留当前阶段和名额占用，核实前不能接受或到岗"),
                    List.of(), withdrawalReasons(), true);
        }
        var interviews = facts.interviews(scope.companyId(), List.of(row.getVisitId()));
        if (interviews.pending().contains(row.getVisitId())) blockers.add("请先完成本轮面试出席登记与评价");
        if (action == Operation.ELIMINATE) {
            if (!definition.ordinary(row.getStage())) blockers.add("当前阶段不允许直接淘汰");
            return new ActionPreviewVO(blockers.isEmpty(), blockers, List.of("淘汰后本次访问的录用草稿将不能发放"),
                    List.of(), definition.reasons(), false);
        }
        if (action == Operation.WITHDRAW) {
            if (!definition.ordinary(row.getStage())) blockers.add("当前阶段不能办理撤回");
            return new ActionPreviewVO(blockers.isEmpty(), blockers, List.of("撤回后不能重新激活或发放旧稿"),
                    List.of(), withdrawalReasons(), false);
        }
        var targets = definition.returns(row.getStage(), interviews, row.getVisitId());
        if (blockers.isEmpty() && targets.isEmpty()) blockers.add("当前访问没有符合条件的退回路径");
        return new ActionPreviewVO(blockers.isEmpty(), blockers, List.of("退回后本次访问的录用草稿将不能发放"),
                targets, List.of(), false);
    }

    private static List<org.openats.modules.application.vo.BoardFlowVO.Reason> withdrawalReasons() {
        return List.of(new org.openats.modules.application.vo.BoardFlowVO.Reason("WITHDRAW", "本人撤回", false));
    }

    @Transactional
    public ApiResponse<RegistrationVO> pause(PauseDTO input) {
        return change(input, Operation.PAUSE, input.getRequestId(), null, input.getReasonCode(), null, null, null);
    }

    @Transactional
    public ApiResponse<RegistrationVO> resume(ResumeDTO input) {
        return change(input, Operation.RESUME, input.getRequestId(), null, null, null, null, null);
    }

    @Transactional
    public ApiResponse<RegistrationVO> withdraw(WithdrawDTO input) {
        return change(input, Operation.WITHDRAW, input.getRequestId(), "WITHDRAWN", "WITHDRAW",
                input.getReason(), input.getEvidenceRef(), input.getVerifiedAt());
    }

    @Transactional
    public ApiResponse<RegistrationVO> eliminate(EliminateDTO input) {
        return change(input, Operation.ELIMINATE, input.getRequestId(), "ELIMINATED", input.getReasonCode(), input.getReason(), null, null);
    }

    @Transactional
    public ApiResponse<RegistrationVO> reactivate(ReactivateDTO input) {
        return change(input, Operation.REACTIVATE, input.getRequestId(), input.getTargetStage(), null, null, input.getEvidenceRef(), input.getVerifiedAt());
    }

    private ApiResponse<RegistrationVO> change(StageVisitDTO input, Operation action, String request,
                                                String target, String reason, String note, String evidence,
                                                java.time.Instant verifiedAt) {
        Long opening = mapper.opening(input.getApplicationId());
        var scope = openings.applicationScope(opening, action);
        if (!permitted(scope, action) || !identity.has("application:board")) return denied();
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setActorId(scope.actorId());
        key.setAssignmentId(scope.assignmentId());
        key.setApplicationId(input.getApplicationId());
        key.setRequestId(request);
        key.setCommand(action.name());
        key.setDigestVersion(2);
        key.setEvidenceRef(evidence);
        key.setVerifiedAt(verifiedAt);
        key.setExitReason(note);
        String original = ApplicationService.digest(2, action.name(), input.getApplicationId(),
                input.getFlowVersion(), input.getVisitId(), input.getExpectedVersion(), target, reason, evidence);
        key.setContentDigest(note == null && verifiedAt == null ? original : ApplicationService.digest(original, note, verifiedAt));
        if (input instanceof PauseDTO pause)
            key.setContentDigest(ApplicationService.digest(original, pause.getReasonNote(), pause.getReviewDate(),
                    pause.getResumeCondition(), pause.getHandlerAssignmentId(), pauses.json(pause.getDispositions())));
        if (input instanceof ResumeDTO resume)
            key.setContentDigest(ApplicationService.digest(original, resume.getPauseId(), resume.getEvidenceRef()));
        var prior = mapper.advanceReceipt(key);
        if (prior != null) {
            if (!scope.assignmentId().equals(prior.getAssignmentId())) return denied();
            if (!key.getCommand().equals(prior.getCommand()) || !key.getContentDigest().equals(prior.getContentDigest()))
                return invalid("请求编号已用于其他内容");
            return ApplicationService.receipt(prior);
        }
        if (mapper.lockApplication(scope.companyId(), input.getApplicationId()) == null) return denied();
        var row = mapper.detail(scope, opening, input.getApplicationId());
        if (row == null || !service.enabled(row.getFlowVersion())) return denied();
        if (!matches(row, input, action)) return invalid("当前访问或版本已变化，请刷新看板");
        var definition = new BoardDefinition(flows.byVersion(scope.companyId(), row.getFlowVersion()));
        var impact = preview(scope, row, action, definition);
        if (!impact.allowed()) return invalid(impact.blockers().get(0));
        key.setSourceVisitId(input.getVisitId());
        key.setFlowVersion(input.getFlowVersion());
        key.setStage(target);
        key.setVersion(row.getVersion() + 1);
        if (action == Operation.PAUSE || action == Operation.RESUME) {
            String error = pauses.apply(row, key, input, impact);
            if (error != null) return invalid(error);
        } else if (impact.withdrawalPending()) {
            if (note != null && !note.isBlank()) return invalid("承诺核实只登记本人意向依据和核实时间");
            key.setStage(row.getStage());
            key.setSourceStage(row.getStage());
            key.setResultVisitId(row.getVisitId());
            key.setReasonCode(reason);
            if (mapper.advance(key, row.getVersion(), opening) != 1) throw new IllegalStateException("撤回意向未登记");
        } else if (action == Operation.ELIMINATE || action == Operation.WITHDRAW) {
            var option = impact.reasons().stream().filter(r -> r.code().equals(reason)).findFirst().orElse(null);
            if (option == null || option.needsNote() && (note == null || note.isBlank()))
                return invalid("请核对终结原因和必要说明");
            key.setSourceStage(row.getStage());
            key.setReasonCode(reason);
            if (mapper.finishSource(key) != 1 || mapper.eliminate(key) != 1)
                throw new IllegalStateException("终结事实与访问不一致");
            if (row.getPauseId() != null) {
                key.setPauseId(row.getPauseId());
                if (mapper.finishPause(key, evidence) != 1) throw new IllegalStateException("撤回未能截断暂停");
            }
        } else {
            if (impact.targets().stream().noneMatch(t -> t.targetStage().equals(target)))
                return invalid("请选择允许重新激活的阶段");
            if (mapper.reactivate(key) != 1) throw new IllegalStateException("淘汰事实已变化");
            key.setResultVisitId(mapper.reactivationVisit(key));
            if (key.getResultVisitId() == null) throw new IllegalStateException("激活访问写入失败");
        }
        if (action == Operation.WITHDRAW) portal.stopContact(input.getApplicationId());
        if (mapper.rememberAdvance(key) != 1) throw new IllegalStateException("应聘回执写入失败");
        return ApplicationService.receipt(key);
    }

    @Transactional
    public ApiResponse<RegistrationVO> returnStage(AdvanceDTO input) {
        return service.move(input, true);
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
