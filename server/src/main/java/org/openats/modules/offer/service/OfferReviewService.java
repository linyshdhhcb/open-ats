package org.openats.modules.offer.service;

import java.util.List;
import org.openats.modules.offer.api.ReviewQueue;
import org.openats.modules.offer.dto.OfferDecisionDTO;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.openats.modules.application.api.VisitAccess.Visit;
import org.openats.modules.opening.api.OfferTerms.Terms;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.DraftAccess;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.offer.dto.OfferSubmitDTO;
import org.openats.modules.offer.entity.OfferEntity;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.offer.mapper.OfferMapper.Review;
import org.openats.modules.opening.api.OfferTerms;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Reviewer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferReviewService implements ReviewQueue {
    private final CurrentStaff identity;
    private final OfferService offers;
    private final OfferMapper mapper;
    private final DraftAccess applications;
    private final OfferTerms terms;
    private final OpeningAccess access;
    private final EmployeeDirectory directory;
    private final OfferCatalog catalog;

    public record Options(String mode, String feedback, String ruleVersion, String previousRule, int roundNo,
                          long taskVersion, Long reviewerAssignment, List<Reviewer> reviewers) {}

    public record Task(long offerId, int roundNo, long taskVersion, long contentVersion, String title,
                       String ruleVersion, String amount, String currency, String period, String agreedDate,
                       OfferCatalog.Snapshot snapshot) {}

    private OfferProperties.Rule rule(OfferEntity row) {
        if (row==null || (!"DRAFT".equals(row.getStatus()) || row.isApplicationIssued()) && !row.correcting()) return null;
        var seats = terms.terms(List.of(row.getSeatId()),false);
        if (seats.size()!=1) return null;
        return rule(row,seats.get(0),directory.departmentName(row.getDepartmentId()));
    }

    private OfferProperties.Rule rule(OfferEntity row, Terms seat, String department) {
        if (seat==null || !(row.correcting()?"OCCUPIED":"OPEN").equals(seat.status()) || !row.getCompanyId().equals(seat.companyId())
                || !row.getAssignmentId().equals(seat.assignmentId())
                || OfferService.changed(row,seat,department)) return null;
        return offers.preview(seat);
    }

    private List<Reviewer> eligible(OfferEntity row, Long submitter) {
        return access.reviewers(row.getCompanyId(),row.getDepartmentId()).stream()
                .filter(r -> !r.employeeId().equals(row.getAuthorId()) && !r.employeeId().equals(submitter)).toList();
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<Options> options(Long id) {
        var view = offers.detail(id).getData();
        if (view==null || !view.currentVisit() && !("EDITING".equals(view.dispatchState()) || "NOTIFIED".equals(view.dispatchState()))) return denied();
        var row = mapper.find(id);
        var actor = identity.currentStaffId();
        if (access.grants(row.getCompanyId(),actor).stream().noneMatch(g -> g.id().equals(row.getAssignmentId())
                && g.permits(row.getDepartmentId(),"OFFER_ISSUE"))) return denied();
        var rule = rule(row);
        var task = mapper.pending(id);
        String mode = rule==null || !rule.isIssueEnabled() ? "BLOCKED" : rule.exempt() ? "EXEMPT"
                : rule.single() ? "SINGLE" : "UNMAPPED";
        if (task!=null && (!"SINGLE".equals(mode) || !task.ruleVersion().equals(rule.getVersion()))) mode="STALE";
        var verdict = mapper.latest(id);
        String feedback = null;
        if (verdict!=null && verdict.contentVersion().equals(row.getContentVersion()) && task==null) {
            if ("RETURNED".equals(verdict.status())) {
                if (view.amount()!=null) feedback = verdict.reason();
                mode = "RETURNED";
            } else if (!view.canIssue() && !"SINGLE".equals(mode)) mode="STALE";
        }
        return ApiResponse.ok(new Options(mode,feedback,rule==null?null:rule.getVersion(),task==null?null:task.ruleVersion(),
                task==null?0:task.roundNo(),task==null?0:task.taskVersion(),task==null?null:task.reviewerAssignment(),
                "SINGLE".equals(mode) ? eligible(row,actor) : List.of()));
    }

    @Override
    public List<Summary> currentReviews(Long company) {
        var rows = mine(company).getData();
        return rows==null ? List.of() : rows;
    }

    public record Decision(long offerId, int roundNo, long version, String decision) {}

    @Transactional
    public ApiResponse<Decision> decide(OfferDecisionDTO input) {
        var actor = identity.currentStaffId();
        var ref = mapper.find(input.getOfferId());
        if (ref==null || !access.lockForWrite(ref.getCompanyId(),List.of(ref.getDepartmentId()),List.of(actor))) return denied();
        var latest = mapper.latest(ref.getOfferId());
        if (latest==null || !actor.equals(latest.reviewerId()) || !latest.roundNo().equals(input.getRoundNo())
                || !latest.contentVersion().equals(input.getContentVersion()) || !latest.ruleVersion().equals(input.getRuleVersion())
                || actor.equals(ref.getAuthorId()) || actor.equals(latest.submitterId())
                || eligible(ref,latest.submitterId()).stream().noneMatch(r -> r.assignmentId().equals(latest.reviewerAssignment())))
            return denied();
        if ("RETURNED".equals(input.getDecision()) && (input.getReason()==null || input.getReason().isBlank())) return conflict();
        var receipt = new Decision(ref.getOfferId(),latest.roundNo(),input.getTaskVersion()+1,input.getDecision());
        if (latest.status().equals(input.getDecision()) && latest.requestId().equals(input.getRequestId())
                && latest.taskVersion()==receipt.version() && latest.reason().equals(Objects.toString(input.getReason(),"")))
            return ApiResponse.ok(receipt);
        if (!"PENDING".equals(latest.status()) || !latest.taskVersion().equals(input.getTaskVersion())
                || mapper.usedReviewKey(ref.getOfferId(),actor,input.getRequestId())) return conflict();
        var seats = terms.terms(List.of(ref.getSeatId()),true);
        var row = mapper.lock(ref.getOfferId());
        if (row==null || seats.size()!=1 || !row.correcting() && !"DRAFT".equals(row.getStatus())
                || !row.getContentVersion().equals(input.getContentVersion())) return conflict();
        var visit = applications.visits(row.getCompanyId(),List.of(row.getVisitId())).get(row.getVisitId());
        if (!visible(row,actor,latest.submitterId(),latest.reviewerAssignment(),access.grants(row.getCompanyId(),actor),
                latest.ruleVersion(),rule(row,seats.get(0),directory.lockDepartmentName(row.getDepartmentId())),visit))
            return denied();
        if (mapper.decide(input,actor)!=1) return conflict();
        return ApiResponse.ok(receipt);
    }

    @Transactional
    public ApiResponse<Review> submit(OfferSubmitDTO input) {
        var ref = mapper.find(input.getOfferId());
        if (ref==null) return denied();
        var subject = ref.correcting() ? correctionSubject(ref) : applications.lockForIssue(ref.getApplicationId(),ref.getSeatId());
        if (subject==null || !subject.companyId().equals(ref.getCompanyId())
                || !subject.assignmentId().equals(ref.getAssignmentId())) return denied();
        if (access.grants(subject.companyId(),subject.actorId()).stream().noneMatch(g ->
                g.id().equals(subject.assignmentId()) && g.permits(ref.getDepartmentId(),"OFFER_READ"))) return denied();
        var row = mapper.lock(input.getOfferId());
        if (row==null || !row.getVersion().equals(input.getExpectedVersion())
                || !row.getContentVersion().equals(input.getContentVersion())
                || row.correcting()!=ref.correcting() || !row.getVisitId().equals(subject.visitId()) || !row.getApplicationVersion().equals(subject.version()))
            return conflict();
        var rule = rule(row);
        if (rule==null || !rule.single() || !input.getRuleVersion().equals(rule.getVersion())) return conflict();
        var actor = subject.actorId();
        var target = eligible(row,actor).stream().filter(r -> r.assignmentId().equals(input.getReviewerAssignment()))
                .findFirst().orElse(null);
        if (target==null || !directory.lockActiveEmployeeIds(List.of(target.employeeId())).contains(target.employeeId()))
            return denied();
        var old = mapper.pending(input.getOfferId());
        boolean first = input.getTaskVersion()==0 && input.getRoundNo()==0;
        if (mapper.usedReviewKey(input.getOfferId(),actor,input.getRequestId())) {
            var receipt = mapper.replayReview(input,actor);
            if (receipt==null || !receipt.reviewerAssignment().equals(input.getReviewerAssignment())
                    || receipt.taskVersion()!=input.getTaskVersion()+1 || (!first && !receipt.roundNo().equals(input.getRoundNo())))
                return conflict();
            return ApiResponse.ok(receipt);
        }
        var verdict = mapper.latest(row.getOfferId());
        if (old==null && verdict!=null && verdict.contentVersion().equals(row.getContentVersion())
                && ("RETURNED".equals(verdict.status()) || offers.authorized(row,rule,true))) return conflict();
        if (old==null ? !first : !old.taskVersion().equals(input.getTaskVersion()) || !old.roundNo().equals(input.getRoundNo())
                || !old.submitterId().equals(actor) || old.reviewerId().equals(target.employeeId())
                || !old.ruleVersion().equals(rule.getVersion()) || !old.contentVersion().equals(row.getContentVersion()))
            return conflict();
        var task = new Review(row.getOfferId(),first ? mapper.nextRound(row.getOfferId()) : old.roundNo(),
                row.getContentVersion(),rule.getVersion(),actor,target.employeeId(),target.assignmentId(),input.getTaskVersion()+1);
        int changed = first ? mapper.sendReview(task,row.getCompanyId(),subject.assignmentId()) : mapper.moveReview(task);
        if (changed!=1 || mapper.reviewEvent(task,actor,first?null:old.reviewerAssignment(),input)!=1)
            throw new IllegalStateException("录用审批记录写入不完整");
        return ApiResponse.ok(task);
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<List<Summary>> mine(Long company) {
        var actor = identity.currentStaffId();
        var grants = access.grants(company,actor);
        if (grants.stream().noneMatch(g -> g.actions().contains("OFFER_APPROVE")
                && g.fields().contains("SALARY"))) return denied();
        var rows = mapper.assigned(company,actor);
        if (rows.isEmpty()) return ApiResponse.ok(List.of());
        var seats = terms.terms(rows.stream().map(OfferEntity::getSeatId).distinct().toList(),false)
                .stream().collect(Collectors.toMap(Terms::seatId,Function.identity()));
        var departments = directory.departmentNames(rows.stream().map(OfferEntity::getDepartmentId).distinct().toList());
        var visits = applications.visits(company,rows.stream().map(OfferEntity::getVisitId).distinct().toList());
        var tasks = rows.stream().filter(row -> {
            var policy = rule(row,seats.get(row.getSeatId()),departments.get(row.getDepartmentId()));
            return visible(row,actor,row.getSubmitterId(),row.getReviewerAssignment(),grants,
                    row.getRuleVersion(),policy,visits.get(row.getVisitId()));
        }).map(row -> new Summary(row.getOfferId(),row.getRoundNo(),row.getTaskVersion(),
                row.getContentVersion(),row.getTitle())).toList();
        return ApiResponse.ok(tasks);
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<Task> detail(Long id, int round, long version) {
        var actor = identity.currentStaffId();
        var row = mapper.find(id);
        var task = mapper.pending(id);
        if (row==null || task==null || task.roundNo()!=round || task.taskVersion()!=version
                || !actor.equals(task.reviewerId()) || !row.getContentVersion().equals(task.contentVersion())) return denied();
        var visit = applications.visits(row.getCompanyId(),List.of(row.getVisitId())).get(row.getVisitId());
        if (!visible(row,actor,task.submitterId(),task.reviewerAssignment(),access.grants(row.getCompanyId(),actor),
                task.ruleVersion(),rule(row),visit)) return denied();
        return ApiResponse.ok(new Task(id,task.roundNo(),task.taskVersion(),row.getContentVersion(),row.getTitle(),task.ruleVersion(),
                row.getAmount().toPlainString(),row.getCurrency(),row.getPeriod(),Objects.toString(row.getAgreedDate(),null),
                catalog.snapshot(row)));
    }

    private DraftAccess.Subject correctionSubject(OfferEntity ref) {
        Long actor=identity.currentStaffId(), company=ref.getCompanyId();
        if (actor==null || !access.lockForWrite(company,ref.getDepartmentId(),actor,actor)) return null;
        var seats=terms.terms(List.of(ref.getSeatId()),true);
        if (seats.size()!=1 || !actor.equals(seats.get(0).ownerId())
                || !applications.lockForDisposition(company,ref.getApplicationId())
                || applications.withdrawalPending(company,ref.getApplicationId())
                || access.grants(company,actor).stream().noneMatch(g -> g.id().equals(ref.getAssignmentId())
                && g.permits(ref.getDepartmentId(),"OFFER_ISSUE")
                && (!seats.get(0).confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")))) return null;
        return new DraftAccess.Subject(company,ref.getOpeningId(),actor,ref.getAssignmentId(),
                ref.getApplicationVersion(),ref.getVisitId(),null);
    }

    private static boolean visible(OfferEntity row, Long actor, Long submitter, Long assignment,
                                   List<OpeningAccess.Grant> grants, String version, OfferProperties.Rule rule, Visit visit) {
        return !actor.equals(row.getAuthorId()) && !actor.equals(submitter)
                && rule!=null && rule.single() && rule.getVersion().equals(version)
                && visit!=null && (row.correcting() ? visit.issuedVisit() && !visit.withdrawalPending() : visit.draft() && row.getApplicationVersion().equals(visit.currentVersion()))
                && grants.stream().anyMatch(g -> g.id().equals(assignment)
                    && g.permits(row.getDepartmentId(),"OFFER_APPROVE") && g.fields().contains("SALARY"));
    }

    private static <T> ApiResponse<T> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    private static <T> ApiResponse<T> conflict() { return ApiResponse.userErrorParam("审批条件已变化，请刷新"); }
}
