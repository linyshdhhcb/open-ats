package org.openats.modules.offer.service;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.api.DraftAccess;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.offer.dto.*;
import org.openats.modules.offer.entity.OfferEntity;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.offer.vo.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.OfferTerms;
import org.openats.modules.opening.api.OfferTerms.Terms;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferService {
    private final CurrentStaff identity;
    private final OfferMapper mapper;
    private final OfferCatalog catalog;

    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<?> history(Long id) {
        var view = detail(id).getData();
        if (view==null) return denied();
        return ApiResponse.ok(catalog.history(id,view.amount()!=null));
    }
    private final DraftAccess applications;
    private final ApplicationAccess openings;
    private final OfferTerms terms;
    private final EmployeeDirectory directory;
    private final OpeningAccess recruiting;
    private final OfferProperties properties;

    @Transactional
    public ApiResponse<OfferReceiptVO> create(OfferCreateDTO input) {
        var subject = applications.lockForDraft(input.getApplicationId(), input.getSeatId());
        if (subject == null) return denied();
        LocalDate date;
        BigDecimal amount = new BigDecimal(input.getAmount());
        try {
            date = input.getAgreedDate() == null ? null : LocalDate.parse(input.getAgreedDate());
            if (amount.signum() <= 0 || (date != null && date.getYear() < 1)
                    || Currency.getInstance(input.getCurrency()).getDefaultFractionDigits() < 0) return invalid();
        } catch (DateTimeException | IllegalArgumentException ex) {
            return invalid();
        }
        boolean legacy = input.getVisitId() == null && input.getFlowVersion() == null;
        if (!legacy && (input.getVisitId() == null || input.getFlowVersion() == null)) return invalid();
        boolean revision = input.getReviseOfferId()!=null;
        if (revision != (input.getDraftVersion()!=null) || revision != (input.getContentVersion()!=null)) return invalid();
        if (revision && recruiting.grants(subject.companyId(),subject.actorId()).stream().noneMatch(g ->
                subject.assignmentId().equals(g.id()) && g.fields().contains("SALARY"))) return denied();
        var current = revision ? mapper.lock(input.getReviseOfferId()) : null;
        if (revision && (current==null || !current.getCompanyId().equals(subject.companyId())
                || !current.getApplicationId().equals(input.getApplicationId()) || !current.getSeatId().equals(input.getSeatId())
                || !current.getAssignmentId().equals(subject.assignmentId()))) return denied();
        if (revision) {
            var replay = mapper.history(current.getOfferId()).stream()
                    .filter(r -> subject.actorId().equals(r.getAuthorId()) && input.getRequestId().equals(r.getRevisionRequest()))
                    .findFirst();
            if (replay.isPresent()) {
                var prior = replay.get();
                if (legacy ? subject.flowVersion()==null || subject.flowVersion()!=1 || prior.getApplicationVersion()!=2L
                        : !input.getVisitId().equals(prior.getVisitId()) || !input.getFlowVersion().equals(subject.flowVersion()))
                    return invalid();
                if (!prior.getDraftVersion().equals(input.getDraftVersion()+1)
                        || prior.getContentVersion()!=input.getContentVersion()+1
                        || !prior.getApplicationVersion().equals(input.getExpectedVersion())
                        || !Objects.equals(prior.getAgreedDate(),date) || prior.getAmount().compareTo(amount)!=0
                        || !prior.getPeriod().equals(input.getPeriod()) || !prior.getCurrency().equals(input.getCurrency())
                        || !catalog.same(prior,input)) return invalid();
                return ApiResponse.ok(new OfferReceiptVO(current.getOfferId(),prior.getDraftVersion(),prior.getContentVersion()));
            }
            if (!"DRAFT".equals(current.getStatus()) || !current.getContentVersion().equals(input.getContentVersion())
                    || !current.getVersion().equals(input.getDraftVersion()) || !current.getVisitId().equals(subject.visitId())
                    || !current.getApplicationVersion().equals(subject.version())) return invalid();
        }
        var old = revision ? null : mapper.prior(subject.companyId(), subject.actorId(), input.getRequestId());
        if (old != null) {
            if (!old.getApplicationId().equals(input.getApplicationId())
                    || !old.getApplicationVersion().equals(input.getExpectedVersion())
                    || !old.getAssignmentId().equals(subject.assignmentId())
                    || !old.getSeatId().equals(input.getSeatId()) || old.getAmount().compareTo(amount) != 0
                    || !old.getCurrency().equals(input.getCurrency()) || !old.getPeriod().equals(input.getPeriod())
                    || !catalog.same(old,input) || !Objects.equals(old.getAgreedDate(), date)) return invalid();
            var visit = applications.visits(subject.companyId(), List.of(old.getVisitId())).get(old.getVisitId());
            if (visit == null || (legacy ? visit.flowVersion() != 1 || old.getApplicationVersion() != 2L
                    : !input.getVisitId().equals(old.getVisitId()) || !input.getFlowVersion().equals(visit.flowVersion())))
                return invalid();
            return receipt(old);
        }
        if (!input.getExpectedVersion().equals(subject.version()) || subject.visitId() == null
                || (legacy ? subject.flowVersion() != 1 || subject.version() != 2L
                        : !input.getVisitId().equals(subject.visitId()) || !input.getFlowVersion().equals(subject.flowVersion())))
            return invalid();
        var locked = terms.terms(List.of(input.getSeatId()), false);
        if (locked.isEmpty()) return invalid();
        var seat = locked.get(0);
        if (!subject.companyId().equals(seat.companyId()) || !subject.openingId().equals(seat.openingId())
                || !subject.assignmentId().equals(seat.assignmentId()) || !"OPEN".equals(seat.status())) return invalid();
        String name = directory.departmentName(seat.departmentId());
        if (name == null || name.isBlank()) return invalid();
        var row = new OfferEntity();
        row.setApplicationId(input.getApplicationId());
        row.setApplicationVersion(subject.version());
        row.setVisitId(subject.visitId());
        row.setCompanyId(subject.companyId());
        row.setOpeningId(subject.openingId());
        row.setAssignmentId(subject.assignmentId());
        row.setCreatedBy(subject.actorId());
        row.setSeatId(seat.seatId());
        row.setSeatNo(seat.seatNo());
        row.setDepartmentId(seat.departmentId());
        row.setDepartmentName(name);
        row.setTitle(seat.title());
        row.setLocation(seat.location());
        row.setSeatLocation(seat.seatLocation());
        row.setAmount(amount);
        row.setCurrency(input.getCurrency());
        row.setPeriod(input.getPeriod());
        row.setAgreedDate(date);
        if (!catalog.prepare(row,input)) return invalid();
        row.setContentVersion(revision ? current.getContentVersion()+1 : 1L);
        row.setDraftVersion(revision ? current.getVersion()+1 : 1L);
        if (revision) {
            row.setOfferId(current.getOfferId());
            row.setVersion(current.getVersion());
            row.setRevisionRequest(input.getRequestId());
            if (mapper.revise(row)!=1) return invalid();
        } else if (mapper.create(row,input.getRequestId())!=1) {
            throw new IllegalStateException("录用草稿写入不完整");
        }
        if (revision) mapper.supersede(row.getOfferId());
        if (mapper.content(row) != 1) {
            throw new IllegalStateException("录用草稿写入不完整");
        }
        return ApiResponse.ok(new OfferReceiptVO(row.getOfferId(),row.getDraftVersion(),row.getContentVersion()));
    }

    static boolean changed(OfferEntity row, Terms seat, String department) {
        return !row.getTitle().equals(seat.title()) || !row.getLocation().equals(seat.location())
                || !row.getSeatLocation().equals(seat.seatLocation()) || !row.getSeatNo().equals(seat.seatNo())
                || !row.getDepartmentId().equals(seat.departmentId()) || !row.getDepartmentName().equals(department);
    }

    @Transactional
    public ApiResponse<IssueReceiptVO> issue(OfferIssueDTO input) {
        var candidate = mapper.find(input.getOfferId());
        if (candidate == null) return denied();
        // Company and current assignment first, then opening, seat, application and draft.
        var subject = applications.lockForIssue(candidate.getApplicationId(), candidate.getSeatId());
        if (subject == null || !subject.companyId().equals(candidate.getCompanyId())
                || !subject.openingId().equals(candidate.getOpeningId())) return denied();
        var old = mapper.replay(subject.companyId(), subject.actorId(), input.getRequestId());
        if (old != null) {
            if (!old.getAssignmentId().equals(subject.assignmentId())) return denied();
            return matches(old, input) && old.getRuleVersion().equals(input.getRuleVersion())
                    ? issued(old) : conflict();
        }
        var row = mapper.lock(input.getOfferId());
        if (row == null || !"DRAFT".equals(row.getStatus()) || !matches(row, input)
                || !row.getApplicationId().equals(candidate.getApplicationId())
                || !row.getApplicationVersion().equals(subject.version()) || !row.getVisitId().equals(subject.visitId()))
            return conflict();
        if (!row.getSeatId().equals(candidate.getSeatId())) return conflict();
        var locked = terms.terms(List.of(row.getSeatId()), false);
        if (locked.isEmpty()) return conflict();
        var seat = locked.get(0);
        if (!subject.companyId().equals(seat.companyId()) || !subject.openingId().equals(seat.openingId())
                || !subject.assignmentId().equals(seat.assignmentId()) || !"OPEN".equals(seat.status())
                || changed(row, seat, directory.lockDepartmentName(seat.departmentId()))) return conflict();
        var rule = preview(seat);
        if (rule == null || !input.getRuleVersion().equals(rule.getVersion()) || !authorized(row,rule,true)) return conflict();
        row.setApprovalMode(rule.getApprovalMode());
        var reservation = terms.occupy(seat, row.getOfferId(), row.getContentVersion());
        if (reservation == null) return conflict();
        // Every failure after claiming the seat must abort the transaction.
        row.setOccupationId(reservation.occupationId());
        row.setIssuedAt(reservation.occupiedAt());
        row.setAssignmentId(subject.assignmentId());
        row.setCreatedBy(subject.actorId());
        row.setRuleVersion(rule.getVersion());
        applications.waitForResponse(subject, row.getApplicationId(), row.getIssuedAt());
        if (mapper.markIssued(row) != 1 || mapper.recordIssue(row, input.getRequestId()) != 1 || mapper.dispatch(row,1,input.getRequestId())!=1) {
            throw new IllegalStateException("录用发放记录写入不完整");
        }
        return issued(row);
    }

    private static boolean matches(OfferEntity row, OfferIssueDTO input) {
        return row.getOfferId().equals(input.getOfferId()) && row.getVersion().equals(input.getExpectedVersion())
                && row.getContentVersion().equals(input.getContentVersion());
    }

    private static ApiResponse<IssueReceiptVO> issued(OfferEntity row) {
        return ApiResponse.ok(new IssueReceiptVO(row.getOfferId(), row.getVersion() + 1, row.getContentVersion(),
                row.getOccupationId(), row.getIssuedAt()));
    }

    private static ApiResponse<IssueReceiptVO> conflict() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "发放条件已变化，请刷新并核对条款、免审规则、应聘与名额");
    }

    private List<Grant> readers(Long company, Long actor) {
        if (actor == null) return List.of();
        return recruiting.grants(company, actor).stream()
                .filter(g -> g.actions().contains(g.manager() ? "OFFER_REASSIGN" : "OFFER_READ")).toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<OfferVO>> queryPage(OfferQueryDTO input) {
        Long company = input.getCompanyId();
        Long actor = identity.currentStaffId();
        var grants = readers(company, actor);
        if (grants.isEmpty()) return denied();
        var readers = grants.stream().filter(g -> !g.manager()).map(Grant::id).toList();
        var managers = grants.stream().filter(Grant::manager).toList();
        var ids = openings.scheduledOpenings(company, actor, readers);
        var handlers = grants.stream().filter(g -> !g.manager() && g.actions().contains("OPENING_CONFIDENTIAL_READ"))
                .map(Grant::id).toList();
        var scope = new OfferMapper.Scope(company, ids, readers, openings.confidentialOpenings(company), handlers,
                managers.stream().map(Grant::department).filter(Objects::nonNull).toList(),
                managers.stream().anyMatch(g -> g.department() == null), input.getOpeningId(), input.getWorkStatus());
        int size = input.getPageSize();
        long total = mapper.count(scope);
        List<OfferEntity> rows = total == 0 ? List.of() : mapper.page(scope, size, (input.getPageNum()-1L)*size);
        var page = new PageResult<OfferVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize((long) size);
        page.setPages((total + size - 1) / size);
        page.setTotal(total);
        page.setList(views(rows, actor, grants));
        page.setEmptyFlag(page.getList().isEmpty());
        return ApiResponse.ok(page);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<OfferVO> detail(Long id) {
        var row = mapper.find(id);
        if (row == null) return denied();
        Long actor = identity.currentStaffId();
        var grants = readers(row.getCompanyId(), actor);
        if (grants.isEmpty()) return denied();
        var result = views(List.of(row), actor, grants);
        return result.isEmpty() ? denied() : ApiResponse.ok(result.get(0));
    }

    private List<OfferVO> views(List<OfferEntity> rows, Long actor, List<Grant> grants) {
        if (rows.isEmpty()) return List.of();
        var current = terms.terms(rows.stream().map(OfferEntity::getSeatId).distinct().toList(), false)
                .stream().collect(Collectors.toMap(Terms::seatId, Function.identity()));
        var names = directory.departmentNames(rows.stream().map(OfferEntity::getDepartmentId).distinct().toList());
        var visits = applications.visits(rows.get(0).getCompanyId(), rows.stream().map(OfferEntity::getVisitId).distinct().toList());
        var priorDuties = terms.priorDuties(rows.get(0).getCompanyId(), rows.stream().map(OfferEntity::getOfferId).toList());
        List<OfferVO> result = new ArrayList<>();
        var databaseTime=mapper.now();
        for (var row : rows) {
            var seat = current.get(row.getSeatId());
            if (seat == null || !row.getCompanyId().equals(seat.companyId())
                    || !row.getOpeningId().equals(seat.openingId())) continue;
            boolean rejected = "REJECTED".equals(row.getStatus());
            boolean pending = "PENDING_RELEASE".equals(row.getWorkStatus());
            boolean manage = rejected && pending && !seat.confidential() && grants.stream().anyMatch(g -> g.manager()
                    && g.permits(row.getDepartmentId(), "OFFER_REASSIGN"));
            Long assignment = rejected ? row.getHandlerAssignmentId() : seat.assignmentId();
            var grant = grants.stream().filter(g -> g.id().equals(assignment)
                    && (!seat.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"))
                    && g.permits(seat.departmentId(), "OFFER_READ")).findFirst();
            if (grant.isEmpty() && !manage) continue;
            var rights = grant.map(Grant::actions).orElse(List.of());
            var priorDuty = priorDuties.get(row.getOfferId());
            boolean actionable = "OCCUPIED".equals(seat.status()) && (priorDuty == null || priorDuty.allows(assignment));
            boolean issued = !"DRAFT".equals(row.getStatus());
            boolean changed = !issued && changed(row, seat, names.get(seat.departmentId()));
            var match = row.correcting() ? preview(seat) : issued || changed || !"OPEN".equals(seat.status()) ? null : preview(seat);
            String rule = issued && !row.correcting() ? row.getRuleVersion() : match == null ? null : match.getVersion();
            var visit = visits.get(row.getVisitId());
            boolean withdrawalPending = visit != null && visit.withdrawalPending() &&
                    ("ISSUED".equals(row.getStatus()) || "ACCEPTED".equals(row.getStatus()));
            boolean active = priorDuty == null && visit != null && visit.draft() && row.getApplicationVersion().equals(visit.currentVersion());
            boolean canIssue = active && match != null && !row.isApplicationIssued() && authorized(row,match,false)
                    && rights.contains("OFFER_ISSUE");
            String amount = actor.equals(seat.ownerId()) && grant.isPresent() && seat.assignmentId().equals(assignment)
                    && grant.get().fields().contains("SALARY") ? row.getAmount().toPlainString() : null;
            result.add(new OfferVO(row.getOfferId(), row.getOpeningId(), row.getApplicationId(), row.getSeatId(),
                    row.getSeatNo(), row.getTitle(), row.getDepartmentId(), row.getDepartmentName(), row.getLocation(), amount,
                    row.getCurrency(), row.getPeriod(), Objects.toString(row.getAgreedDate(), null), row.getVersion(),
                    row.getContentVersion(), row.getStatus(), changed, rule != null, rule, canIssue,
                    row.getOccupationId(), row.getIssuedAt(), row.getWorkStatus(), row.getResponseId(),
                    Objects.toString(row.getRespondedAt(), null), rejected ? row.getHandlerAssignmentId() : null,
                    rejected ? row.getHandlerEmployeeId() : null, row.getOnboardingId(),
                    Objects.toString(row.getPlannedDate(), null), Objects.toString(row.getActualDate(), null),
                    Objects.toString(row.getVerifiedAt(), null),
                    actionable && OfferActionService.live(row,databaseTime) && "ISSUED".equals(row.getStatus()) && rights.contains("OFFER_RESPOND"),
                    actionable && manage, actionable && rejected && pending && rights.contains("OFFER_RELEASE"),
                    actionable && !withdrawalPending && "PENDING_ARRIVAL".equals(row.getWorkStatus())
                            && rights.contains("OFFER_ARRIVAL"),
                    row.getVisitId(), visit == null ? null : visit.flowVersion(), active, withdrawalPending,row.getIssueSeq(),
                    Objects.toString(row.getDeadline(),null),row.getDispatchState(),
                    actionable && rights.contains("OFFER_ISSUE"),
                    actionable && amount!=null && rights.containsAll(List.of("OFFER_ISSUE","OFFER_CREATE","SALARY_WRITE")),
                    actionable && rights.contains("OFFER_RELEASE"),
                    rights.contains("OFFER_ARRIVAL") ? row.getHandoff() : null, rights.contains("ONBOARD_EXPORT"),
                    actionable && !withdrawalPending && rights.contains("OFFER_ARRIVAL")
                            && identity.has("offer:confirmArrival") ? row.getDelayReason() : null,
                    actionable && rights.contains("OFFER_ARRIVAL") && "PENDING_ARRIVAL".equals(row.getWorkStatus())
                            ? new org.openats.modules.application.api.Joining.Plan(row.getOfferId(),row.getVersion(),
                            row.getPlannedDate(),row.getRequestedDate(),row.isPlanConfirmed(),row.getMaterialRevision(),row.isMaterialVerified()) : null));
        }
        return result;
    }

    boolean authorized(OfferEntity row, OfferProperties.Rule rule, boolean lock) {
        if (!rule.isIssueEnabled()) return false;
        var decision = mapper.latest(row.getOfferId());
        if (decision==null || !row.getContentVersion().equals(decision.contentVersion())) return rule.exempt();
        if (!rule.single() || !"APPROVED".equals(decision.status()) || !rule.getVersion().equals(decision.ruleVersion())
                || decision.reviewerId().equals(row.getAuthorId()) || decision.reviewerId().equals(decision.submitterId()))
            return false;
        if (lock && !directory.lockActiveEmployeeIds(List.of(decision.reviewerId())).contains(decision.reviewerId()))
            return false;
        if (recruiting.reviewers(row.getCompanyId(),row.getDepartmentId()).stream().noneMatch(r ->
                r.assignmentId().equals(decision.reviewerAssignment()) && r.employeeId().equals(decision.reviewerId()))) return false;
        row.setApprovalRound(decision.roundNo());
        return true;
    }

    OfferProperties.Rule preview(Terms seat) {
        var matching = properties.getRules().stream().filter(r -> seat.companyId().equals(r.getCompanyId())
                && seat.departmentId().equals(r.getDepartmentId())).toList();
        if (matching.size() != 1) return null;
        String version = matching.get(0).getVersion();
        return version == null || version.isBlank() || version.length() > 64 ? null : matching.get(0);
    }

    private static ApiResponse<OfferReceiptVO> receipt(OfferEntity row) {
        return ApiResponse.ok(new OfferReceiptVO(row.getOfferId(), 1L, 1L));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "请核对报价、应聘版本、名额与请求编号");
    }
}
