package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.*;
import org.openats.modules.application.entity.CaseEntity;
import org.openats.modules.application.entity.CaseEventEntity;
import org.openats.modules.application.mapper.ApplicationCaseMapper;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.vo.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.openats.modules.opening.api.CaseOpenings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApplicationCaseService {
    private static final ZoneId BUSINESS = ZoneId.of("Asia/Shanghai");
    private static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule());
    private final CurrentStaff identity;
    private final ApplicationCaseMapper cases;
    private final ApplicationMapper applications;
    private final ApplicationAccess access;
    private final CaseOpenings openings;
    private final ApplicationService service;
    private final List<org.openats.modules.application.api.CorrectionWork> dependencies;

    private Scope scope(Long opening, String action) {
        if (opening == null || !identity.has("application:board") || !identity.has("application:caseRead")) return null;
        var scope = access.applicationScope(opening, ApplicationAccess.Operation.BOARD);
        return scope != null && !scope.restricted() && scope.actions().contains("APPLICATION_CASE_READ")
                && scope.actions().contains("APPLICATION_CASE_" + action) ? scope : null;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<CaseTargetVO>> caseTargets(CaseTargetsDTO input) {
        Long id = input.getSourceApplicationId();
        Long opening = applications.opening(id);
        var scope = scope(opening, "CREATE");
        if (scope == null) return denied();
        var row = applications.detail(scope, opening, id);
        if (row == null || row.isClosedPeriod() || row.getVisitId() == null && !"CORRECTION".equals(input.getCaseType())
                || cases.replaced(scope.companyId(), id) || !row.getVersion().equals(input.getSourceVersion()))
            return conflict("请刷新来源应聘");
        var items = openings.targets(scope, opening, input.getKeyword());
        int size = input.getPageSize(), number = input.getPageNum();
        var result = items.stream().skip((number - 1L) * size).limit(size)
                .map(r -> new CaseTargetVO(r.openingId(), r.title(), r.version())).toList();
        return ApiResponse.ok(page(number, size, items.size(), result));
    }

    @Transactional
    public ApiResponse<CaseReceiptVO> caseCreate(CaseCreateDTO input) {
        Long id = input.getSourceApplicationId();
        Long opening = applications.opening(id);
        var initial = scope(opening, "CREATE");
        if (initial == null) return denied();
        var pair = openings.lock(initial.companyId(), opening, input.getTargetOpeningId());
        var scope = scope(opening, "CREATE");
        if (pair == null || scope == null || !pair.selectable()) return denied();
        var event = event(scope, "CASE_CREATE", "CREATE", input.getRequestId(), input.getSourceVersion(),
                input.getTargetOpeningVersion(), input.getEvidenceRef(), input);
        var prior = cases.prior(event);
        if (prior != null) return replay(event, prior);
        if (!pair.sourceOpen() || !pair.accepting() || !input.getTargetOpeningVersion().equals(pair.targetVersion()))
            return conflict("职位状态或版本已变化，请重新选择");
        if (applications.lockApplication(scope.companyId(), id) == null) return denied();
        var row = applications.detail(scope, opening, id);
        if (row == null || row.isClosedPeriod() || row.getVisitId() == null && !"CORRECTION".equals(input.getCaseType())
                || cases.replaced(scope.companyId(), id) || !row.getVersion().equals(input.getSourceVersion()))
            return conflict("请刷新来源应聘");
        if ("CORRECTION".equals(input.getCaseType()) ? input.getCorrectionReason() == null
                || input.getCorrectionReason().isBlank() : input.getCorrectionReason() != null)
            return conflict("请核对更正原因");
        if (cases.pending(input.getCaseType(), scope.companyId(), id, input.getTargetOpeningId()))
            return conflict("该转荐正在办理，请先核对原事项");
        event.setDecisionVersion(1L);
        event.setCaseId(cases.create(input, event, id, input.getTargetOpeningId()));
        return record(event);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<CaseVO>> casePage(CasePageDTO input) {
        var scope = scope(input.getOpeningId(), "READ");
        if (scope == null) return denied();
        int number = input.getPageNum(), size = input.getPageSize();
        long count = cases.count(scope.companyId(), input);
        var rows = cases.list(scope.companyId(), input, (number - 1L) * size);
        var versions = openings.versions(scope.companyId(), rows.stream().map(CaseEntity::getTargetOpeningId).distinct().toList());
        var list = rows.stream().map(row -> view(scope, row, input.getSide(), versions.get(row.getTargetOpeningId()), false)).toList();
        return ApiResponse.ok(page(number, size, count, list));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<CaseVO> caseDetail(CaseDetailDTO input) {
        var scope = scope(input.getOpeningId(), "READ");
        if (scope == null) return denied();
        var row = cases.find(scope.companyId(), input.getCaseId(), false);
        if (!visible(row, input.getOpeningId(), input.getSide())) return denied();
        var version = openings.versions(scope.companyId(), List.of(row.getTargetOpeningId())).get(row.getTargetOpeningId());
        return ApiResponse.ok(view(scope, row, input.getSide(), version, true));
    }

    private static boolean visible(CaseEntity row, Long opening, String side) {
        return row != null && opening.equals("SOURCE".equals(side) ? row.getSourceOpeningId() : row.getTargetOpeningId());
    }

    private CaseVO view(Scope scope, CaseEntity row, String side, Long version, boolean detail) {
        boolean source = "SOURCE".equals(side);
        var allowed = allowed(scope, row, side, version);
        boolean correction = "CORRECTION".equals(row.getCaseType());
        boolean both = correction && detail && !source && both(row);
        if (correction && !both) allowed = allowed.stream().filter(d -> !d.startsWith("CORRECT_")).toList();
        var existing = detail && (allowed.contains("ACCEPT_EXISTING") || allowed.contains("CORRECT_EXISTING"))
                ? cases.existing(row) : null;
        boolean deciding = detail && scope.actions().contains("APPLICATION_CASE_DECISION")
                && identity.has("application:caseDecision");
        boolean events = deciding || detail && source && scope.actions().contains("APPLICATION_CASE_CREATE")
                && identity.has("application:caseCreate");
        boolean local = deciding && source == "REVOKED".equals(row.getStatus())
                && (!"CORRECTED".equals(row.getStatus()) || both);
        return new CaseVO(row.getCaseId(), row.getCaseType(), row.getStatus(), row.getVersion(), row.getSourceVersion(),
                version, source ? row.getSourceApplicationId() : null, source ? null : row.getTargetOpeningId(),
                source ? null : row.getTargetApplicationId(), row.getCreatedAt(), row.getVerifiedAt(),
                row.getIntentDate(), row.getIntentAt(), row.getPrecision(), row.getExpiresAt(), allowed, existing,
                both && "CORRECTED".equals(row.getStatus()), scope.actorId().equals(row.getCreatedBy()),
                both ? row.getCorrectionReason() : null, local ? row.getDecidedBy() : null,
                detail ? row.getEffectiveAt() : null, events ? cases.events(scope.companyId(), row.getCaseId(), source) : null);
    }

    private List<String> allowed(Scope scope, CaseEntity row, String side, Long version) {
        if (!identity.has("application:caseDecision") || !scope.actions().contains("APPLICATION_CASE_DECISION")
                || !List.of("PENDING", "VERIFIED").contains(row.getStatus())) return List.of();
        if (row.getExpiresAt() != null && !row.getExpiresAt().isAfter(Instant.now()))
            return "TARGET".equals(side) ? List.of("EXPIRE") : List.of();
        if ("SOURCE".equals(side)) return List.of("REVOKE");
        var result = new ArrayList<String>();
        result.add("REJECT");
        if (scope.accepting() && (scope.lastClosedAt() == null || row.getCreatedAt().isAfter(scope.lastClosedAt()))) {
            if (!"VERIFIED".equals(row.getStatus()) || !Objects.equals(version, row.getVerifiedOpeningVersion()))
                result.add("VERIFY");
            else {
                boolean correction = "CORRECTION".equals(row.getCaseType());
                if (correction && scope.actorId().equals(row.getCreatedBy())) return List.copyOf(result);
                result.add(correction ? "CORRECT_EXISTING" : "ACCEPT_EXISTING");
                if (scope.actions().contains("APPLICATION_REGISTER") && identity.has("application:register"))
                    result.add(correction ? "CORRECT_NEW" : "ACCEPT_NEW");
            }
        }
        return List.copyOf(result);
    }

    @Transactional
    public ApiResponse<CaseReceiptVO> caseDecision(CaseDecisionDTO input) {
        var opening = input.getOpeningId();
        var initial = scope(opening, "DECISION");
        if (initial == null) return denied();
        var company = initial.companyId();
        var original = cases.find(company, input.getCaseId(), false);
        if (!visible(original, opening, input.getSide())) return denied();
        var pair = openings.lock(company, original.getSourceOpeningId(), original.getTargetOpeningId());
        var scope = scope(opening, "DECISION");
        if (pair == null || scope == null || !scope.companyId().equals(company)) return denied();
        String decision = input.getDecision();
        if ("ACCEPT_NEW".equals(decision) && (!scope.actions().contains("APPLICATION_REGISTER")
                || !identity.has("application:register") || input.getMaterial() != null
                && input.getMaterial().getAssetId() != null && (!scope.contact() || !identity.has("application:query"))))
            return denied();
        var event = event(scope, "CASE_DECISION", decision, input.getRequestId(), input.getSourceVersion(),
                input.getTargetOpeningVersion(), input.getEvidenceRef(), input);
        event.setCaseId(input.getCaseId());
        var prior = cases.prior(event);
        if (prior != null) return replay(event, prior);
        if (!validShape(input)) return conflict("请核对本次决定所需的意向、依据和目标材料");
        if (!input.getTargetOpeningVersion().equals(pair.targetVersion())) return conflict("目标职位已变化，请刷新核对");
        var ids = new ArrayList<Long>();
        ids.add(original.getSourceApplicationId());
        if (input.getTargetApplicationId() != null) {
            if (!"TARGET".equals(input.getSide()) || !opening.equals(applications.opening(input.getTargetApplicationId())))
                return denied();
            ids.add(input.getTargetApplicationId());
        }
        if (cases.lockApplications(company, ids).size() != ids.size()) return denied();
        var row = cases.find(company, input.getCaseId(), true);
        if (!visible(row, opening, input.getSide())) return denied();
        if (!row.getVersion().equals(input.getExpectedVersion()) || !row.getSourceVersion().equals(input.getSourceVersion()))
            return conflict("转荐或来源应聘已变化，请刷新核对");
        if (scope.lastClosedAt() != null && !row.getCreatedAt().isAfter(scope.lastClosedAt())
                && (!access.continues(company, opening, "CASE", row.getCaseId(), scope.assignmentId())
                || decision.startsWith("ACCEPT_") || "VERIFY".equals(decision)))
            return conflict("关岗前事项仅可按原轮次核实收尾");
        if (!allowed(scope, row, input.getSide(), pair.targetVersion()).contains(decision))
            return conflict("当前状态或办理侧不支持此决定，请重新核实");
        if (decision.startsWith("ACCEPT_")) {
            if (access.continues(company, row.getSourceOpeningId(), "CASE", row.getCaseId(), null))
                return conflict("来源轮次已关闭");
            if (cases.replaced(company, row.getSourceApplicationId())
                    || input.getTargetApplicationId() != null && cases.replaced(company, input.getTargetApplicationId())
                    || !pair.accepting() || !pair.sourceOpen()) return conflict("请先核实职位的接收和续办范围");
            if (row.getSubmissionKey() != null && cases.submitted(row))
                return conflict("同次提交已处理，请核对已有受理结果");
            var existing = cases.existing(row);
            if ("ACCEPT_EXISTING".equals(decision)) {
                if (existing.stream().noneMatch(r -> r.applicationId().equals(input.getTargetApplicationId())
                        && r.version().equals(input.getTargetVersion()))) return conflict("请核对同次提交及目标应聘版本");
                event.setResultApplicationId(input.getTargetApplicationId());
                event.setTargetVersion(input.getTargetVersion());
            } else {
                if (!existing.isEmpty() && !Boolean.TRUE.equals(input.getIndependent()))
                    return conflict("已有目标应聘，请先核实是否为另一次独立申请");
                var created = service.acceptTransfer(material(row, input.getMaterial()), scope, row.getCandidateId());
                if (created.getData() == null) return conflict("请核对目标材料、本人姓名和办理权限");
                event.setResultApplicationId(created.getData().applicationId());
                event.setTargetVersion(created.getData().version());
            }
        }
        event.setDecisionVersion(row.getVersion() + 1);
        if (cases.decide(event, input, status(decision)) != 1) throw new IllegalStateException("转荐决定未生效");
        return record(event);
    }

    private Scope correctionScope(Long opening) {
        if (!identity.has("application:caseDecision") || !identity.has("application:correct")
                || !identity.has("application:metricAdjust")) return null;
        var scope = scope(opening, "DECISION");
        return scope != null && scope.actions().containsAll(List.of("APPLICATION_CORRECT", "APPLICATION_METRIC_ADJUST"))
                ? scope : null;
    }

    private boolean both(CaseEntity row) {
        return correctionScope(row.getTargetOpeningId()) != null && correctionScope(row.getSourceOpeningId()) != null;
    }

    private static boolean correction(CaseEntity row, Long opening) {
        return visible(row, opening, "TARGET") && "CORRECTION".equals(row.getCaseType());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<List<CorrectionMetricVO>> correctionMetrics(CorrectionMetricsDTO input) {
        var target = correctionScope(input.getOpeningId());
        if (target == null) return denied();
        var row = cases.find(target.companyId(), input.getCaseId(), false);
        if (!correction(row, input.getOpeningId()) || !both(row) || !"CORRECTED".equals(row.getStatus())) return denied();
        var at = input.getAsOf() == null ? Instant.now() : input.getAsOf();
        if (at.isAfter(Instant.now())) return conflict("登记时点不能晚于现在");
        return ApiResponse.ok(metrics(row, at, false, row.getTargetApplicationId()));
    }

    private List<CorrectionMetricVO> metrics(CaseEntity row, Instant at, boolean preview, Long targetId) {
        var result = new ArrayList<CorrectionMetricVO>();
        var month = row.getIntentDate().withDayOfMonth(1);
        var sourceMonth = (row.getAdjustedDate() == null ? row.getAppliedDate() : row.getAdjustedDate()).withDayOfMonth(1);
        result.add(metric(row, row.getSourceOpeningId(), sourceMonth, at, preview ? -1 : 0));
        var existing = targetId == null ? null : cases.existing(row).stream()
                .filter(e -> e.applicationId().equals(targetId)).findFirst().orElse(null);
        var previous = existing == null ? null : existing.appliedDate().withDayOfMonth(1);
        if (previous != null && !previous.equals(month))
            result.add(metric(row, row.getTargetOpeningId(), previous, at, preview ? -1 : 0));
        result.add(metric(row, row.getTargetOpeningId(), month, at, preview && !month.equals(previous) ? 1 : 0));
        return List.copyOf(result);
    }

    private CorrectionMetricVO metric(CaseEntity row, Long opening, LocalDate date, Instant at, int change) {
        long raw = cases.countMetric(true, row.getCompanyId(), opening, date, at);
        long revised = cases.countMetric(false, row.getCompanyId(), opening, date, at) + change;
        boolean known = row.getEffectiveAt() == null || !row.getEffectiveAt().isAfter(at);
        var month = known ? java.time.YearMonth.from((row.getEffectiveAt() == null ? at : row.getEffectiveAt())
                .atZone(BUSINESS)).toString() : null;
        return new CorrectionMetricVO(opening, java.time.YearMonth.from(date).toString(), raw, revised, revised - raw,
                month, known ? 1 : 0);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<CorrectionPreviewVO> correctionPreview(CorrectionPreviewDTO input) {
        var target = correctionScope(input.getOpeningId());
        if (target == null) return denied();
        var row = cases.find(target.companyId(), input.getCaseId(), false);
        if (!correction(row, input.getOpeningId())) return denied();
        var source = correctionScope(row.getSourceOpeningId());
        if (source == null || target.actorId().equals(row.getCreatedBy())) return denied();
        return preview(input, row, source, target);
    }

    private ApiResponse<CorrectionPreviewVO> preview(CorrectionPreviewDTO input, CaseEntity row, Scope source, Scope target) {
        var versions = openings.versions(row.getCompanyId(), List.of(row.getSourceOpeningId(), row.getTargetOpeningId()));
        if (!row.getVersion().equals(input.getExpectedVersion()) || !row.getSourceVersion().equals(input.getSourceVersion())
                || !input.getTargetOpeningVersion().equals(versions.get(row.getTargetOpeningId()))
                || !allowed(target, row, "TARGET", input.getTargetOpeningVersion()).contains(input.getDecision()))
            return conflict("请刷新并重新核实事项及两岗办理资格");
        var blockers = new ArrayList<String>();
        var existing = cases.existing(row);
        if ("CORRECT_EXISTING".equals(input.getDecision())) {
            if (existing.stream().noneMatch(e -> e.applicationId().equals(input.getTargetApplicationId())
                    && e.version().equals(input.getTargetVersion()))) return conflict("请重新核对同次申请");
            if (cases.replaced(row.getCompanyId(), input.getTargetApplicationId())) blockers.add("目标已被更正，不能重复或循环关联");
        } else {
            if (input.getTargetVersion() != null || input.getTargetApplicationId() != null) return conflict("请核对目标选择");
            if (!existing.isEmpty()) blockers.add("请先核实同一人在目标岗已有的申请");
        }
        if (cases.replaced(row.getCompanyId(), row.getSourceApplicationId())) return conflict("来源已被更正");
        var app = applications.detail(source, row.getSourceOpeningId(), row.getSourceApplicationId());
        if (app == null) return denied();
        if (app.isClosedPeriod()) blockers.add("原应聘已关岗，请核实原轮次处置");
        var impacts = new ArrayList<org.openats.modules.application.api.CorrectionWork.Impact>();
        if (dependencies.size() != 2) blockers.add("下游事实未核实");
        for (var dependency : dependencies) impacts.addAll(dependency.impacts(row.getCompanyId(), row.getSourceApplicationId()));
        if (app.getPauseId() != null) impacts.add(new org.openats.modules.application.api.CorrectionWork.Impact(
                "PAUSE", app.getPauseId(), row.getSourceVersion(), "PAUSED"));
        boolean concealed = false;
        var visible = new ArrayList<org.openats.modules.application.api.CorrectionWork.Impact>();
        for (var item : impacts) {
            if ("OFFER".equals(item.type()) && (!source.actions().contains("OFFER_READ") || !identity.has("offer:query"))
                    || ("INTERVIEW".equals(item.type()) || "EVALUATION".equals(item.type()))
                    && (!source.schedule() || !identity.has("interview:query"))) {
                concealed = true;
                continue;
            }
            visible.add(item);
            if ("OFFER".equals(item.type()) && !"DRAFT".equals(item.status()) && !"RELEASED".equals(item.status()))
                blockers.add("请先核实原录用承诺、释放与到岗事实");
            if ("INTERVIEW".equals(item.type()) && ("PENDING".equals(item.status()) || "PRESENT".equals(item.status())))
                blockers.add("请先完成原面试出席登记及评价");
        }
        if (concealed) blockers.add("关联事项尚需授权人员核实");
        if (List.of("WAIT_RESPONSE", "PENDING_ARRIVAL", "ARRIVED").contains(row.getStage()))
            blockers.add("原应聘存在承诺或到岗事实");
        var metrics = metrics(row, Instant.now(), true, input.getTargetApplicationId());
        String digest = ApplicationService.digest(2, row.getCaseId(), row.getVersion(), row.getSourceVersion(),
                source.actorId(), source.assignmentId(), target.assignmentId(), versions.get(row.getSourceOpeningId()),
                input.getTargetOpeningVersion(), input.getDecision(), input.getTargetApplicationId(), input.getTargetVersion(),
                impacts, metrics);
        return ApiResponse.ok(new CorrectionPreviewVO(digest, blockers, visible, metrics,
                row.getCorrectionReason(), row.getEvidenceRef()));
    }

    @Transactional
    public ApiResponse<CaseReceiptVO> correct(CorrectDTO input) {
        var opening = input.getOpeningId();
        var initial = correctionScope(opening);
        if (initial == null) return denied();
        Long company = initial.companyId();
        var original = cases.find(company, input.getCaseId(), false);
        if (!correction(original, opening) || !both(original) || initial.actorId().equals(original.getCreatedBy())) return denied();
        var pair = openings.lock(company, original.getSourceOpeningId(), opening);
        var source = correctionScope(original.getSourceOpeningId());
        var target = correctionScope(opening);
        if (source == null || target == null || pair == null) return denied();
        boolean create = "CORRECT_NEW".equals(input.getDecision());
        if (create != (input.getMaterial() != null)) return conflict("请核对目标材料");
        if (create && (!identity.has("application:register") || !target.actions().contains("APPLICATION_REGISTER")
                || input.getMaterial().getAssetId() != null && (!target.contact() || !identity.has("application:query"))))
            return denied();
        var event = event(target, "CASE_DECISION", input.getDecision(), input.getRequestId(), input.getSourceVersion(),
                input.getTargetOpeningVersion(), input.getEvidenceRef(), input);
        event.setCaseId(original.getCaseId());
        var prior = cases.prior(event);
        if (prior != null) return replay(event, prior);
        if (!pair.accepting() || !pair.sourceOpen()) return conflict("请核实两岗办理状态");
        var ids = new ArrayList<Long>();
        ids.add(original.getSourceApplicationId());
        if (!create) {
            if (input.getTargetApplicationId() == null || !opening.equals(applications.opening(input.getTargetApplicationId())))
                return denied();
            ids.add(input.getTargetApplicationId());
        }
        if (cases.lockApplications(company, ids).size() != ids.size()) return denied();
        var row = cases.find(company, input.getCaseId(), true);
        if (!correction(row, opening)) return denied();
        var plan = preview(input, row, source, target).getData();
        if (plan == null || !plan.blockers().isEmpty() || !input.getPreviewDigest().equals(plan.previewDigest()))
            return conflict("原预览已失效或仍有未结事项，请重新核对");
        if (row.getSubmissionKey() != null && cases.submitted(row)) return conflict("该次申请已受理");
        try {
            event.setDisposition(JSON.writeValueAsString(plan.impacts()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法记录更正处置", ex);
        }
        if (create) {
            var created = service.acceptTransfer(material(row, input.getMaterial()), target, row.getCandidateId());
            if (created.getData() == null) return conflict("请核对目标材料、姓名及经办权限");
            event.setResultApplicationId(created.getData().applicationId());
            event.setTargetVersion(created.getData().version());
        } else {
            event.setResultApplicationId(input.getTargetApplicationId());
            event.setTargetVersion(input.getTargetVersion());
        }
        Long id = row.getSourceApplicationId();
        var app = applications.detail(source, row.getSourceOpeningId(), id);
        boolean active = app.getVisitId() != null;
        event.setDecisionVersion(row.getVersion() + 1);
        if (cases.closePause(event, id, source.assignmentId()) != (app.getPauseId() == null ? 0 : 1)
                || cases.closeVisit(event, id, source.assignmentId()) != (active ? 1 : 0)
                || cases.markCorrected(row, active) != 1 || cases.decide(event, input, "CORRECTED") != 1)
            throw new IllegalStateException("来源状态已变化，更正已回滚");
        return record(event);
    }

    private static boolean validShape(CaseDecisionDTO input) {
        if ("VERIFY".equals(input.getDecision())) {
            var now = Instant.now();
            var date = input.getIntentDate();
            var at = input.getIntentAt();
            if (input.getIntentScope() == null || date == null || date.getYear() < 1
                    || date.isAfter(now.atZone(BUSINESS).toLocalDate())
                    || input.getExpiresAt() != null && !input.getExpiresAt().isAfter(now)) return false;
            if ("DATE".equals(input.getPrecision()) ? at != null : !"INSTANT".equals(input.getPrecision())
                    || at == null || at.isAfter(now) || !at.atZone(BUSINESS).toLocalDate().equals(date)) return false;
        } else if (input.getIntentScope() != null || input.getIntentDate() != null || input.getPrecision() != null
                || input.getIntentAt() != null || input.getExpiresAt() != null) return false;
        boolean link = "ACCEPT_EXISTING".equals(input.getDecision());
        boolean create = "ACCEPT_NEW".equals(input.getDecision());
        return link == (input.getTargetApplicationId() != null) && link == (input.getTargetVersion() != null)
                && create == (input.getMaterial() != null) && (create || input.getIndependent() == null);
    }

    private static RegisterDTO material(CaseEntity row, CaseMaterialDTO input) {
        var data = new RegisterDTO();
        data.setOpeningId(row.getTargetOpeningId());
        data.setName(input.getName());
        data.setPhone(input.getPhone());
        data.setEmail(input.getEmail());
        data.setResumeText(input.getResumeText());
        data.setBodyFormat(input.getBodyFormat());
        data.setAssetId(input.getAssetId());
        data.setSourceCode(input.getSourceCode());
        data.setAppliedDate(row.getIntentDate());
        data.setAppliedAt(row.getIntentAt());
        data.setPrecision(row.getPrecision());
        data.setIntentConfirmed(true);
        data.setEvidenceRef(row.getIntentEvidenceRef());
        return data;
    }

    private static CaseEventEntity event(Scope scope, String command, String decision, String request,
                                         Long sourceVersion, Long targetVersion, String evidence, Object input) {
        var event = new CaseEventEntity();
        event.setCompanyId(scope.companyId());
        event.setActorId(scope.actorId());
        event.setAssignmentId(scope.assignmentId());
        event.setCommand(command);
        event.setDecision(decision);
        event.setRequestId(request);
        event.setSourceVersion(sourceVersion);
        event.setTargetOpeningVersion(targetVersion);
        event.setEvidenceRef(evidence);
        try {
            event.setContentDigest(ApplicationService.digest(2, command, JSON.writeValueAsString(input)));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("转荐请求无法核对", ex);
        }
        return event;
    }

    private ApiResponse<CaseReceiptVO> record(CaseEventEntity event) {
        if (event.getCaseId() == null || cases.record(event) != 1) throw new IllegalStateException("转荐事件记录失败");
        return replay(event, event);
    }

    private static ApiResponse<CaseReceiptVO> replay(CaseEventEntity key, CaseEventEntity prior) {
        if (!key.getAssignmentId().equals(prior.getAssignmentId())) return denied();
        if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict("请求编号已用于其他内容");
        return ApiResponse.ok(new CaseReceiptVO(prior.getCaseId(), status(prior.getDecision()),
                prior.getDecisionVersion(), prior.getResultApplicationId()));
    }

    private static String status(String decision) {
        return switch (decision) {
            case "CORRECT_NEW", "CORRECT_EXISTING" -> "CORRECTED";
            case "CREATE" -> "PENDING";
            case "VERIFY" -> "VERIFIED";
            case "REJECT" -> "REJECTED";
            case "REVOKE" -> "REVOKED";
            case "EXPIRE" -> "EXPIRED";
            case "ACCEPT_NEW", "ACCEPT_EXISTING" -> "ACCEPTED";
            default -> throw new IllegalArgumentException("未知转荐决定");
        };
    }

    private static <T> PageResult<T> page(int number, int size, long total, List<T> items) {
        var page = new PageResult<T>();
        page.setPageNum((long) number);
        page.setPageSize((long) size);
        page.setTotal(total);
        page.setPages((total + size - 1) / size);
        page.setList(items);
        page.setEmptyFlag(items.isEmpty());
        return page;
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
