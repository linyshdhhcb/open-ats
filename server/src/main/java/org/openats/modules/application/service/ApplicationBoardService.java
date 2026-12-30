package org.openats.modules.application.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.api.VisitFacts;
import org.openats.modules.application.dto.BoardFlowsDTO;
import org.openats.modules.application.dto.BoardQueryDTO;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.application.vo.BoardCardVO;
import org.openats.modules.application.vo.BoardFlowVO;
import org.openats.modules.candidate.api.CandidateMaterials;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Company, opening, visit and action projections for the recruiting board. */
@Service
@RequiredArgsConstructor
public class ApplicationBoardService {
    private final CurrentStaff identity;
    private final ApplicationAccess openings;
    private final ApplicationService applications;
    private final ApplicationMapper mapper;
    private final FlowMapper flows;
    private final VisitFacts facts;
    private final CandidateMaterials materials;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<List<BoardFlowVO>> boardFlows(BoardFlowsDTO input) {
        Long opening = input.getOpeningId();
        var scope = openings.applicationScope(opening, Operation.BOARD);
        if (!applications.visible(scope, opening)) return denied();
        return ApiResponse.ok(mapper.boardFlows(scope, opening).stream()
                .map(BoardDefinition::new).map(BoardDefinition::view).toList());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<BoardCardVO>> queryPage(BoardQueryDTO input) {
        Long opening = input.getOpeningId();
        var scope = openings.applicationScope(opening, Operation.BOARD);
        if (!applications.visible(scope, opening)) return denied();
        if ((input.getStage() == null) == (input.getCapability() == null))
            return invalid("请按阶段或办理能力选择一种筛选方式");
        if ("SCHEDULE".equals(input.getCapability()) && (!scope.schedule() || !identity.has("interview:schedule"))
                || "DRAFT".equals(input.getCapability()) && (!scope.draft() || !identity.has("offer:create"))) return denied();
        if (input.getStage() != null && input.getFlowVersion() == null) return invalid("请核对流程版本");
        int size = input.getPageSize();
        boolean allowDynamic = applications.dynamicEnabled();
        long total = mapper.boardCount(scope, opening, input, allowDynamic);
        var rows = mapper.boardPage(scope, opening, input, allowDynamic, (input.getPageNum() - 1L) * size);
        BoardDefinition definition = null;
        if (input.getStage() != null && !rows.isEmpty() && !scope.restricted()
                && applications.enabled(input.getFlowVersion())) {
            definition = new BoardDefinition(flows.byVersion(scope.companyId(), input.getFlowVersion()));
        }
        var active = definition;
        boolean readCases = scope.actions().contains("APPLICATION_CASE_READ") && identity.has("application:caseRead");
        boolean createCases = readCases && scope.actions().contains("APPLICATION_CASE_CREATE") && identity.has("application:caseCreate");
        boolean allowAdvance = scope.advance() && identity.has("application:advance");
        boolean allowPause = scope.actions().contains("APPLICATION_PAUSE") && identity.has("application:pause");
        boolean allowResume = scope.actions().contains("APPLICATION_RESUME") && identity.has("application:resume");
        boolean allowReturn = scope.actions().contains("APPLICATION_RETURN_STAGE") && identity.has("application:returnStage");
        boolean allowEliminate = scope.actions().contains("APPLICATION_ELIMINATE") && identity.has("application:eliminate");
        boolean allowWithdraw = scope.actions().contains("APPLICATION_WITHDRAW") && identity.has("application:withdraw");
        boolean allowReactivate = scope.actions().contains("APPLICATION_REACTIVATE") && identity.has("application:reactivate");
        var interviews = facts.interviews(scope.companyId(), rows.stream().map(ApplicationEntity::getVisitId)
                .filter(java.util.Objects::nonNull).toList());
        var snapshots = materials.snapshots(scope.companyId(),
                rows.stream().map(ApplicationEntity::getResumeId).toList(), false);
        var prior = rows.stream().filter(ApplicationEntity::isClosedPeriod).toList();
        var continued = openings.assigned(scope, opening, "APPLICATION", prior.stream()
                .map(ApplicationEntity::getApplicationId).toList());
        var continuedPauses = openings.assigned(scope, opening, "PAUSE", prior.stream()
                .map(ApplicationEntity::getPauseId).filter(java.util.Objects::nonNull).toList());
        var result = new PageResult<BoardCardVO>();
        result.setPageNum(input.getPageNum().longValue());
        result.setPageSize((long) size);
        result.setPages((total + size - 1) / size);
        result.setTotal(total);
        result.setEmptyFlag(rows.isEmpty());
        result.setList(rows.stream().map(row -> {
            boolean paused = row.getPauseId() != null;
            boolean assigned = !row.isClosedPeriod() || continued.contains(row.getApplicationId())
                    && (!paused || continuedPauses.contains(row.getPauseId()));
            boolean reassign = PauseService.needsReassignment(scope, row) || paused && !assigned && !scope.restricted();
            boolean eligible = !row.isClosedPeriod() && !paused && allowAdvance && active != null && row.getVisitId() != null;
            List<BoardFlowVO.Target> targets = eligible ? active.targets(row.getStage(), interviews, row.getVisitId()) : List.of();
            List<BoardFlowVO.Target> waiverTargets = eligible ? active.waiverTargets(row.getStage(), interviews, row.getVisitId()) : List.of();
            var actions = new java.util.ArrayList<String>();
            if (active != null) {
                if (readCases) actions.add("APPLICATION_CASE_READ");
                if (createCases && !row.isClosedPeriod() && !row.isCorrected()) actions.add("APPLICATION_CASE_CREATE");
                if (assigned && allowWithdraw && row.getVisitId() != null && !row.isWithdrawalPending()) actions.add("APPLICATION_WITHDRAW");
                if (!paused && !row.isClosedPeriod() && allowPause && active.ordinary(row.getStage())) actions.add("APPLICATION_PAUSE");
                if (paused && allowResume && !reassign) actions.add("APPLICATION_RESUME");
                if (!paused && !row.isClosedPeriod() && allowReturn && active.hasReturn(row.getStage())) actions.add("APPLICATION_RETURN_STAGE");
                if (assigned && !paused && allowEliminate && active.ordinary(row.getStage())) actions.add("APPLICATION_ELIMINATE");
                if (!row.isClosedPeriod() && allowReactivate && row.getTerminalVisitId() != null) actions.add("APPLICATION_REACTIVATE");
            }
            return new BoardCardVO(row.getApplicationId(), opening, snapshots.get(row.getResumeId()).name(),
                    row.getStage(), row.getVersion(), row.getAppliedDate(), row.getEnteredAt(), !targets.isEmpty(),
                    row.getFlowVersion(), row.getVisitId(),
                    row.isCorrected() && !"CORRECTED".equals(row.getStage()) ? row.getStageLabel() + "（已更正）" : row.getStageLabel(), targets,
                    List.copyOf(actions), scope.restricted() ? null : row.getTerminalVisitId(),
                    !scope.restricted() && row.isWithdrawalPending(), paused,
                    scope.restricted() ? null : row.getPauseId(), row.getReviewDate(), reassign, row.isClosedPeriod(),
                    waiverTargets, waiverTargets.isEmpty() ? List.of() : interviews.waivable().get(row.getVisitId()));
        }).toList());
        return ApiResponse.ok(result);
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
