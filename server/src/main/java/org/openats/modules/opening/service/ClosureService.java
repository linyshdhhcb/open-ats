package org.openats.modules.opening.service;

import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.opening.api.ClosureWork;
import org.openats.modules.opening.api.ClosureWork.Fact;
import org.openats.modules.opening.api.FlowCatalog;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.mapper.ClosureMapper;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.*;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClosureService {
    private final OpeningMapper openings;
    private final ClosureMapper mapper;
    private final CurrentStaff identity;
    private final OpeningAccess access;
    private final SeatService capacity;
    private final FlowCatalog flows;
    private final List<ClosureWork> sources;

    private record Context(OpeningVO row, Long actor, List<Grant> grants) {
        Grant grant(String command) { return OpeningService.authorized(row, grants, "OPENING_" + command); }
    }

    private Context context(Long id, boolean lock) {
        var actor = identity.currentStaffId();
        var row = openings.find(id, false);
        if (actor == null || row == null) return null;
        if (lock) {
            var company = row.getCompanyId();
            if (!access.lockForWrite(company, row.getDepartmentId(), actor, actor)) return null;
            row = openings.find(id, true);
            if (row == null || !company.equals(row.getCompanyId())) return null;
        }
        return new Context(row, actor, access.grants(row.getCompanyId(), actor));
    }

    private record Ref(String type, Long id) {}
    private static Ref ref(DispositionVO item) { return new Ref(item.getObjectType(), item.getObjectId()); }

    private Map<Ref, Fact> facts(OpeningVO row) {
        if (sources.size() != 3 || !sources.stream().map(ClosureWork::domain).collect(Collectors.toSet())
                .equals(Set.of("APPLICATION", "INTERVIEW", "OFFER"))) return null;
        Map<Ref, Fact> result = new LinkedHashMap<>();
        for (var source : sources) {
            var items = source.inspectOpening(row.getCompanyId(), row.getOpeningId(), row.getOwnerAssignmentId());
            if (items == null) return null;
            for (var item : items) if (result.put(new Ref(item.type(), item.id()), item) != null) return null;
        }
        return result;
    }

    private Map<Long, Grant> handlers(OpeningVO row, Collection<Fact> facts) {
        var ids = facts.stream().map(Fact::assignment).filter(Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? Map.of() : access.activeAssignments(row.getCompanyId(), ids);
    }

    private static boolean eligible(OpeningVO row, Fact fact, Map<Long, Grant> grants) {
        var grant = fact.assignment() == null ? null : grants.get(fact.assignment());
        if (grant == null || !grant.permits(row.getDepartmentId(), fact.action())) return false;
        if ("INTERVIEW".equals(fact.type())) return true;
        if (row.isConfidential() && !grant.actions().contains("OPENING_CONFIDENTIAL_READ")) return false;
        return switch (fact.type()) {
            case "APPLICATION" -> grant.actions().contains("APPLICATION_WITHDRAW")
                    || grant.actions().contains("APPLICATION_ELIMINATE")
                    || List.of("WAIT_RESPONSE", "PENDING_ARRIVAL").contains(fact.state());
            case "CASE" -> grant.actions().contains("APPLICATION_CASE_READ");
            case "OFFER" -> grant.actions().contains("OFFER_READ");
            default -> true;
        };
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<ClosurePreviewVO> closePreview(ClosurePreviewDTO input) {
        var ctx = context(input.getOpeningId(), false);
        if (ctx == null || ctx.grant("CLOSE") == null) return denied();
        if (!current(input, ctx.row()) || "CLOSED".equals(ctx.row().getIntakeStatus())) return conflict();
        return ApiResponse.ok(preview(ctx));
    }

    private static boolean current(ClosurePreviewDTO input, OpeningVO row) {
        return input.getPeriodId().equals(row.getPeriodId()) && input.getExpectedVersion().equals(row.getVersion());
    }

    private ClosurePreviewVO preview(Context ctx) {
        var row = ctx.row();
        var blockers = new ArrayList<String>();
        var items = new ArrayList<DispositionVO>();
        var company = row.getCompanyId();
        var facts = facts(row);
        if (facts == null) return new ClosurePreviewVO(null, List.of("下游事项未核实"), List.of("MESSAGE","PUBLISH"), List.of());
        var handlers = handlers(row, facts.values());
        var previous = mapper.rows(company, row.getOpeningId(), false).stream()
                .map(ClosureService::ref).collect(Collectors.toSet());
        capacity.describe(company, List.of(row), true);
        if (row.getSeats().stream().anyMatch(SeatVO::isAnomaly) || row.getSeatCount() != row.getEffectiveCount())
            blockers.add("名额与录用事实不一致，请先核实");
        for (var entry : facts.entrySet()) {
            var fact = entry.getValue();
            if (previous.contains(entry.getKey()) || fact.finished() && fact.caseId() == null && !"DRAFT".equals(fact.type()))
                continue;
            var item = new DispositionVO();
            item.setObjectType(fact.type());
            item.setObjectId(fact.id());
            item.setObjectVersion(fact.version());
            item.setObjectDigest(OpeningService.command(company, ctx.actor(), "FACT", "", fact).getContentDigest());
            item.setState(fact.state());
            if (fact.finished()) {
                item.setCaseId(fact.caseId());
                item.setDecisionOptions(List.of(fact.caseId() == null ? "RESOLVED" : "TRANSFERRED"));
            } else if (eligible(row, fact, handlers)) {
                item.setDecisionOptions(List.of("CONTINUE"));
                item.setHandlerAssignmentId(fact.assignment());
            } else {
                item.setDecisionOptions(List.of());
                blockers.add("存在未获有效续办授权的事项，请先完成原业务交接");
            }
            items.add(item);
        }
        items.sort(Comparator.comparing(DispositionVO::getObjectType).thenComparing(DispositionVO::getObjectId));
        String digest = OpeningService.command(company, ctx.actor(), "PREVIEW", "", company, ctx.actor(),
                ctx.grant("CLOSE").id(), row.getOpeningId(), row.getPeriodId(), row.getVersion(), row.getIntakeStatus(),
                row.getOwnerAssignmentId(), row.getFullFactId(), row.getFullNoticeStatus(), row.getSeats(), items).getContentDigest();
        return new ClosurePreviewVO(digest, blockers.stream().distinct().toList(), List.of("MESSAGE","PUBLISH"), items);
    }
    @Transactional
    public ApiResponse<ClosureReceiptVO> close(CloseDTO input) { return write(input, "CLOSE"); }

    @Transactional
    public ApiResponse<ClosureReceiptVO> reopen(ClosureCommandDTO input) { return write(input, "REOPEN"); }

    @Transactional
    public ApiResponse<ClosureReceiptVO> resolveDisposition(DispositionDTO input) {
        if (input.getResolutionRef() == null || input.getResolutionRef().isBlank()
                || input.getNextHandlerAssignmentId() != null) return conflict();
        return write(input, "RESOLVE_DISPOSITION");
    }

    @Transactional
    public ApiResponse<ClosureReceiptVO> reassignDisposition(DispositionDTO input) {
        if (input.getResolutionRef() != null || input.getNextHandlerAssignmentId() == null) return conflict();
        return write(input, "REASSIGN_DISPOSITION");
    }

    private ApiResponse<ClosureReceiptVO> write(ClosureCommandDTO input, String command) {
        var ctx = context(input.getOpeningId(), true);
        if (ctx == null || ctx.grant(command) == null) return denied();
        var row = ctx.row();
        var grant = ctx.grant(command);
        var key = OpeningService.command(row.getCompanyId(), ctx.actor(), command, input.getRequestId(),
                row.getOpeningId(), input.getPeriodId(), input.getExpectedVersion(), input.getReason(),
                input instanceof CloseDTO c ? c.getPreviewDigest() : null,
                input instanceof CloseDTO c ? c.getDispositions() : null,
                input instanceof DispositionDTO d ? d.getDispositionId() : null,
                input instanceof DispositionDTO d ? d.getNextHandlerAssignmentId() : null,
                input instanceof DispositionDTO d ? d.getResolutionRef() : null);
        var prior = openings.receipt(key);
        if (prior != null) {
            if (!grant.id().equals(prior.getAssignmentId())) return denied();
            if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict();
            return receipt(prior);
        }
        key.setAssignmentId(grant.id());
        key.setOpeningId(row.getOpeningId());
        key.setPeriodId(input.getPeriodId());
        key.setVersion(row.getVersion());
        key.setResultVersion(input.getExpectedVersion() + 1);
        key.setReason(input.getReason());
        if (input instanceof DispositionDTO disposition) return decide(ctx, disposition, key);
        if (!current(input, row)) return conflict();
        key.setResultType("PERIOD");
        key.setVersion(key.getResultVersion());
        key.setBeforeStatus(row.getIntakeStatus());
        if (input instanceof CloseDTO close) {
            if ("CLOSED".equals(row.getIntakeStatus())) return conflict();
            var plan = preview(ctx);
            if (!plan.blockers().isEmpty() || !close.getPreviewDigest().equals(plan.previewDigest())
                    || !select(plan.items(), close.getDispositions())) return conflict();
            key.setAfterStatus("CLOSED");
            for (var item : plan.items()) one(mapper.insert(key, item));
            one(mapper.finish(key));
        } else {
            if (!"CLOSED".equals(row.getIntakeStatus())) return conflict();
            var owner = access.grants(row.getCompanyId(), row.getOwnerEmployeeId()).stream()
                    .filter(g -> g.id().equals(row.getOwnerAssignmentId()) && !g.manager()
                            && g.permits(row.getDepartmentId(), "OPENING_READ")
                            && (!row.isConfidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"))).findFirst();
            var flow = flows.revision(row.getCompanyId(), row.getFlowRevisionId());
            capacity.describe(row.getCompanyId(), List.of(row), true);
            if (owner.isEmpty() || flow == null || !flow.published() || row.getAvailableCount() == 0
                    || row.getSeatCount() != row.getEffectiveCount() || row.getSeats().stream().anyMatch(SeatVO::isAnomaly))
                return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "请先核对负责人、已发布流程、名额配置及未冻结空席");
            key.setAfterStatus("ACCEPTING");
            key.setPeriodId(Objects.requireNonNull(mapper.reopen(key)));
        }
        key.setResultId(key.getPeriodId());
        one(mapper.change(key));
        one(openings.remember(key));
        return receipt(key);
    }

    private static boolean select(List<DispositionVO> items, List<CloseDTO.Choice> selected) {
        if (items.size() != selected.size()) return false;
        var indexed = items.stream().collect(Collectors.toMap(ClosureService::ref, item -> item));
        for (var choice : selected) {
            var item = indexed.remove(new Ref(choice.objectType(), choice.objectId()));
            if (item == null || !item.getDecisionOptions().contains(choice.decision())
                    || !Objects.equals(item.getObjectVersion(), choice.objectVersion())
                    || !item.getObjectDigest().equals(choice.objectDigest())
                    || !Objects.equals(item.getHandlerAssignmentId(), choice.handlerAssignmentId())
                    || !Objects.equals(item.getCaseId(), choice.caseId())) return false;
            boolean pending = "CONTINUE".equals(choice.decision());
            if (pending && choice.resolutionRef() != null) return false;
            String evidence = item.getCaseId() == null ? choice.resolutionRef() : "CASE-" + item.getCaseId();
            if (!pending && (evidence == null || evidence.isBlank())) return false;
            item.setResolutionRef(evidence);
            item.setDecision(choice.decision());
            item.setStatus(pending ? "PENDING" : "RESOLVED");
        }
        return indexed.isEmpty();
    }

    private ApiResponse<ClosureReceiptVO> decide(Context ctx, DispositionDTO input, OpeningReceiptEntity key) {
        var facts = facts(ctx.row());
        if (facts == null) return conflict();
        var rows = mapper.rows(key.getCompanyId(), key.getOpeningId(), true);
        var item = rows.stream().filter(r -> input.getDispositionId().equals(r.getDispositionId())
                && input.getPeriodId().equals(r.getPeriodId())).findFirst().orElse(null);
        if (item == null || "RESOLVE_DISPOSITION".equals(key.getCommand())
                && !key.getAssignmentId().equals(item.getHandlerAssignmentId())
                && (ctx.grant("CLOSE") == null || !identity.has("opening:close"))) return denied();
        if (!item.getVersion().equals(input.getExpectedVersion())) return conflict();
        enrich(ctx, item, facts.get(ref(item)), handlers(ctx.row(), facts.values()));
        key.setResultType("DISPOSITION");
        key.setResultId(item.getDispositionId());
        if ("REASSIGN_DISPOSITION".equals(key.getCommand())) {
            if (!item.isCanReassign() || !input.getNextHandlerAssignmentId().equals(item.getNextHandlerAssignmentId()))
                return conflict();
            key.setPreviousHandlerAssignmentId(item.getHandlerAssignmentId());
            key.setNextHandlerAssignmentId(item.getNextHandlerAssignmentId());
        } else {
            if (!item.isCanResolve()) return conflict();
            item.setResolutionRef(input.getResolutionRef());
        }
        one(mapper.decide(key, item));
        one(openings.remember(key));
        return receipt(key);
    }

    private void enrich(Context ctx, DispositionVO item, Fact fact, Map<Long, Grant> handlers) {
        item.setState(fact == null ? "UNKNOWN" : fact.state());
        if (fact == null || !"PENDING".equals(item.getStatus())) return;
        boolean matching = item.getHandlerAssignmentId().equals(fact.assignment());
        item.setCanResolve(fact.finished() && matching && ctx.grant("RESOLVE_DISPOSITION") != null
                && (ctx.grant("RESOLVE_DISPOSITION").id().equals(item.getHandlerAssignmentId())
                    || ctx.grant("CLOSE") != null && identity.has("opening:close"))
                && identity.has("opening:resolveDisposition"));
        if (!matching && eligible(ctx.row(), fact, handlers) && ctx.grant("REASSIGN_DISPOSITION") != null
                && identity.has("opening:reassignDisposition")) {
            item.setCanReassign(true);
            item.setNextHandlerAssignmentId(fact.assignment());
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<DispositionVO>> dispositionPage(DispositionPageDTO input) {
        var ctx = context(input.getOpeningId(), false);
        if (ctx == null || !(ctx.grant("CLOSE") != null && identity.has("opening:close")
                || ctx.grant("RESOLVE_DISPOSITION") != null && identity.has("opening:resolveDisposition")
                || ctx.grant("REASSIGN_DISPOSITION") != null && identity.has("opening:reassignDisposition"))) return denied();
        var facts = facts(ctx.row());
        if (facts == null) return conflict();
        boolean all = ctx.grant("CLOSE") != null && identity.has("opening:close")
                || ctx.grant("REASSIGN_DISPOSITION") != null && identity.has("opening:reassignDisposition");
        var rows = mapper.rows(ctx.row().getCompanyId(), input.getOpeningId(), false).stream()
                .filter(r -> all || ctx.grant("RESOLVE_DISPOSITION").id().equals(r.getHandlerAssignmentId()))
                .filter(r -> input.getPeriodId() == null || input.getPeriodId().equals(r.getPeriodId()))
                .filter(r -> input.getStatus() == null || input.getStatus().equals(r.getStatus()))
                .filter(r -> input.getObjectType() == null || input.getObjectType().equals(r.getObjectType())).toList();
        int size = input.getPageSize(), number = input.getPageNum();
        var list = rows.stream().skip((number - 1L) * size).limit(size).toList();
        var handlers = handlers(ctx.row(), facts.values());
        list.forEach(r -> enrich(ctx, r, facts.get(ref(r)), handlers));
        var result = new PageResult<DispositionVO>();
        result.setPageNum((long) number);
        result.setPageSize((long) size);
        result.setTotal((long) rows.size());
        result.setPages((rows.size() + size - 1L) / size);
        result.setList(list);
        result.setEmptyFlag(list.isEmpty());
        return ApiResponse.ok(result);
    }

    private static ApiResponse<ClosureReceiptVO> receipt(OpeningReceiptEntity key) {
        return ApiResponse.ok(new ClosureReceiptVO(key.getOpeningId(), key.getPeriodId(), key.getResultVersion(), key.getResultId()));
    }

    private static void one(int n) { if (n != 1) throw new IllegalStateException("关岗事务已回滚"); }
    private static <T> ApiResponse<T> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    private static <T> ApiResponse<T> conflict() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "轮次、授权或处置事项已变化，请刷新后重新核实");
    }
}
