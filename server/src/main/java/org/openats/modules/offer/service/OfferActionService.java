package org.openats.modules.offer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.*;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.DraftAccess;
import org.openats.modules.offer.dto.*;
import org.openats.modules.offer.entity.OfferActionEntity;
import org.openats.modules.offer.entity.OfferEntity;
import org.openats.modules.offer.mapper.OfferActionMapper;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.offer.vo.OfferActionVO;
import org.openats.modules.opening.api.OfferTerms;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferActionService implements org.openats.modules.application.api.OnlineOffer {
    @Override
    public String notice(Long application) {
        if (application==null) return null;
        var id=actions.issued(application);
        if (id==null) return null;
        var row=offers.find(id);
        if (row==null || row.getDispatchState()==null) return null;
        if (row.correcting()) return "CORRECTING";
        if ("WITHDRAWN".equals(row.getDispatchState())) return "WITHDRAWN";
        if ("EXPIRED".equals(row.getDispatchState()) || "LIVE".equals(row.getDispatchState()) && !live(row,offers.now())) return "EXPIRED";
        return null;
    }

    @Override
    public Terms current(Long application) {
        Long id = application == null ? null : actions.issued(application);
        if (id == null) return null;
        var row = offers.find(id);
        if (row == null || !"ISSUED".equals(row.getStatus()) || row.getIssuedAt() == null || !live(row,offers.now())) return null;
        var snapshot = catalog.snapshot(row);
        return new Terms(id,row.getVersion(),row.getContentVersion(),row.getOccupationId(),row.getTitle(),
                row.getLocation(),row.getAmount(),row.getCurrency(),row.getPeriod(),row.getAgreedDate(),
                snapshot==null ? null : snapshot.body(), snapshot==null ? java.util.List.of() :
                snapshot.items().stream().filter(OfferCatalog.Line::visible)
                        .map(i -> new org.openats.modules.application.api.OnlineOffer.Item(i.label(),i.amount())).toList(),row.getIssueSeq(),java.util.Objects.toString(row.getDeadline(),null));
    }

    @Override
    @Transactional
    public boolean respond(Long company, Long application, Long accessId, Reply input) {
        var candidate = offers.find(input.offerId());
        if (candidate == null || !company.equals(candidate.getCompanyId())
                || !application.equals(candidate.getApplicationId())) return false;
        var seats = terms.terms(List.of(candidate.getSeatId()), true);
        if (seats.isEmpty() || !applications.lockForDisposition(company, application)
                || offers.lock(input.offerId()) == null) return false;
        var row = offers.find(input.offerId());
        var seat = seats.get(0);
        if (!input.contentVersion().equals(row.getContentVersion()) || !input.occupationId().equals(row.getOccupationId())
                || !seat.seatId().equals(row.getSeatId()) || !company.equals(seat.companyId())) return false;
        String prior = actions.onlineDecision(input.offerId(),accessId);
        if (prior != null) return sequence(row,input.issueSeq()) && prior.equals(input.decision()) && row.getVersion() == input.version()+1;
        Instant now = offers.now();
        if (!live(row,now) || !sequence(row,input.issueSeq())) return false;
        if (!"ISSUED".equals(row.getStatus()) || !input.version().equals(row.getVersion())
                || !"OCCUPIED".equals(seat.status()) || now.isBefore(row.getIssuedAt())
                || applications.withdrawalPending(company,application)) return false;
        var claim = new OfferTerms.Claim(company,seat.seatId(),row.getOfferId(),row.getOriginalContent(),row.getOccupationId(),now);
        if (!terms.active(claim)) return false;
        var key = new OfferActionEntity();
        key.setOfferId(row.getOfferId());
        key.setCompanyId(company);
        key.setVersion(row.getVersion()+1);
        key.setRecordedAt(now);
        key.setActorId(seat.ownerId());
        key.setAssignmentId(seat.assignmentId());
        key.setEvidence("本人门户答复 · 发放版本 " + row.getContentVersion());
        String status = applyResponse(row,key,input.decision(),now,accessId);
        one(actions.change(key,status));
        terms.reviseOccupied(company,row.getOpeningId(),row.getSeatId());
        return true;
    }

    private String applyResponse(OfferEntity row, OfferActionEntity key, String decision, Instant at, Long accessId) {
        boolean accept = "ACCEPT".equals(decision);
        one(actions.respond(key,decision,at,accessId));
        if (accept) one(actions.onboard(row.getOfferId(),row.getAgreedDate()));
        transition(row,key,"WAIT_RESPONSE",accept ? "PENDING_ARRIVAL" : "REJECTED",at);
        return accept ? "ACCEPTED" : "REJECTED";
    }

    private static boolean sequence(OfferEntity row,Integer seq) {
        return seq==null ? row.getDeadline()==null && Integer.valueOf(1).equals(row.getIssueSeq()) : seq.equals(row.getIssueSeq());
    }
    static boolean live(OfferEntity row,Instant now) {
        return "LIVE".equals(row.getDispatchState()) && (row.getDeadline()==null || now.isBefore(row.getDeadline()));
    }

    private static final ZoneId BUSINESS = ZoneId.of("Asia/Shanghai");
    private final CurrentStaff identity;
    private final OpeningAccess access;
    private final OfferTerms terms;
    private final DraftAccess applications;
    private final OfferMapper offers;
    private final OfferCatalog catalog;
    private final OfferActionMapper actions;
    private static final com.fasterxml.jackson.databind.ObjectWriter COMMAND = new ObjectMapper()
            .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule()).writer();

    @Transactional
    public ApiResponse<OfferActionVO> execute(OfferActionDTO input) {
        Long actor = identity.currentStaffId();
        var candidate = offers.find(input.getOfferId());
        if (actor == null || candidate == null) return denied();
        Long company = candidate.getCompanyId();
        Long department = candidate.getDepartmentId();
        Long target = input instanceof OfferReassignDTO move ? move.getNewEmployeeId() : actor;
        if (!access.lockForWrite(company, department, actor, target)) return denied();
        // Reload after taking the company lock shared with revocation, handoff and issue.
        var seats = terms.terms(List.of(candidate.getSeatId()), true);
        if (!applications.lockForDisposition(company, candidate.getApplicationId())) return denied();
        if (offers.lock(input.getOfferId()) == null) return denied();
        var row = offers.find(input.getOfferId());
        if (row == null || !candidate.getSeatId().equals(row.getSeatId())
                || !candidate.getApplicationId().equals(row.getApplicationId())) return denied();
        if (seats.isEmpty()) return denied();
        var seat = seats.get(0);
        if (!company.equals(seat.companyId()) || !department.equals(seat.departmentId())
                || !row.getOpeningId().equals(seat.openingId())) return denied();
        var grants = access.grants(company, actor);
        String operation;
        Grant grant;
        if (input instanceof OfferReassignDTO) {
            operation = "reassign";
            grant = grants.stream().filter(g -> g.manager() && g.permits(department, "OFFER_REASSIGN"))
                    .findFirst().orElse(null);
        } else if (input instanceof OfferConfirmReleaseDTO) {
            operation = "confirmRelease";
            grant = assigned(grants, department, row.getHandlerAssignmentId(), "OFFER_RELEASE");
        } else if (input instanceof OfferRespondOfflineDTO) {
            operation = "respondOffline";
            grant = assigned(grants, department, seat.assignmentId(), "OFFER_RESPOND");
        } else if (input instanceof OfferConfirmArrivalDTO) {
            operation = "confirmArrival";
            grant = assigned(grants, department, seat.assignmentId(), "OFFER_ARRIVAL");
        } else return denied();
        if (grant == null) return denied();
        if (seat.confidential() && (!grant.actions().contains("OPENING_CONFIDENTIAL_READ")
                || (!(input instanceof OfferConfirmReleaseDTO) && !seat.assignmentId().equals(grant.id()))))
            return denied();
        var priorDuty = terms.priorDuties(company, List.of(row.getOfferId())).get(row.getOfferId());
        if (priorDuty != null && !(input instanceof OfferReassignDTO) && !priorDuty.allows(grant.id())) return denied();
        var key = key(input, company, actor, grant.id(), operation);
        var old = actions.prior(key);
        if (old != null) {
            if (!grant.id().equals(old.getAssignmentId())) return denied();
            return old.getContentDigest().equals(key.getContentDigest()) ? receipt(old) : conflict();
        }
        if (!input.getExpectedVersion().equals(row.getVersion()) || !input.getContentVersion().equals(row.getContentVersion())
                || !input.getOccupationId().equals(row.getOccupationId()) || !"OCCUPIED".equals(seat.status())) return conflict();
        var claim = new OfferTerms.Claim(company, row.getSeatId(), row.getOfferId(), row.getOriginalContent(),
                row.getOccupationId(), key.getRecordedAt());
        if (!terms.active(claim)) return conflict();
        String status = row.getStatus();
        if (input instanceof OfferRespondOfflineDTO reply) {
            if (!live(row,offers.now()) || !sequence(row,reply.getIssueSeq()) || !"ISSUED".equals(status) || reply.getRespondedAt().isBefore(row.getIssuedAt())
                    || reply.getRespondedAt().isAfter(key.getRecordedAt())) return conflict();
            boolean accept = "ACCEPT".equals(reply.getDecision());
            if (accept && applications.withdrawalPending(company, row.getApplicationId())) return conflict();
            status = applyResponse(row,key,reply.getDecision(),reply.getRespondedAt(),null);
        } else if (input instanceof OfferReassignDTO move) {
            if (!"PENDING_RELEASE".equals(row.getWorkStatus()) || !move.getResponseId().equals(row.getResponseId())
                    || !move.getPreviousAssignmentId().equals(row.getHandlerAssignmentId())
                    || target.equals(row.getHandlerEmployeeId())) return conflict();
            var eligible = access.grants(company, target).stream().filter(g -> !g.manager()
                    && g.permits(department, "OFFER_RELEASE") && g.actions().contains("OFFER_READ")
                    && (!seat.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"))).toList();
            if (eligible.size() != 1) return denied();
            key.setPreviousAssignmentId(row.getHandlerAssignmentId());
            key.setNextAssignmentId(eligible.get(0).id());
            one(actions.reassign(key, target));
        } else if (input instanceof OfferConfirmReleaseDTO release) {
            if (!"PENDING_RELEASE".equals(row.getWorkStatus()) || !release.getResponseId().equals(row.getResponseId())
                    || !Boolean.TRUE.equals(release.getRevoked())) return conflict();
            one(actions.release(key));
            terms.settle(claim, false);
        } else if (input instanceof OfferConfirmArrivalDTO arrival) {
            if (!"PENDING_ARRIVAL".equals(row.getWorkStatus()) || !arrival.getOnboardingId().equals(row.getOnboardingId()))
                return conflict();
            if (applications.withdrawalPending(company, row.getApplicationId())) return conflict();
            LocalDate date;
            try {
                date = LocalDate.parse(arrival.getActualDate());
            } catch (DateTimeException e) {
                return conflict();
            }
            if (date.isAfter(key.getRecordedAt().atZone(BUSINESS).toLocalDate())
                    || date.isBefore(row.getRespondedAt().atZone(BUSINESS).toLocalDate())) return conflict();
            one(actions.arrive(key, date));
            terms.settle(claim, true);
            transition(row, key, "PENDING_ARRIVAL", "ARRIVED", key.getRecordedAt());
        }
        one(actions.change(key, status));
        one(actions.record(key));
        if (input instanceof OfferConfirmArrivalDTO && priorDuty == null)
            terms.recordArrival(company, row.getOpeningId(), row.getOnboardingId(), key.getRecordedAt());
        if (input instanceof OfferRespondOfflineDTO || input instanceof OfferReassignDTO)
            terms.reviseOccupied(company, row.getOpeningId(), row.getSeatId());
        return receipt(key);
    }

    private void transition(OfferEntity row, OfferActionEntity key, String before, String after, java.time.Instant factAt) {
        applications.transition(new DraftAccess.Transition(key.getCompanyId(), row.getApplicationId(),
                key.getActorId(), key.getAssignmentId(), before, after, key.getRecordedAt(), factAt));
    }

    private static Grant assigned(List<Grant> grants, Long dept, Long assignment, String action) {
        return grants.stream().filter(g -> !g.manager() && g.id().equals(assignment)
                && g.permits(dept, action) && g.actions().contains("OFFER_READ")).findFirst().orElse(null);
    }

    private OfferActionEntity key(OfferActionDTO input, Long company, Long actor, Long assignment, String operation) {
        var key = new OfferActionEntity();
        key.setCompanyId(company);
        key.setActorId(actor);
        key.setAssignmentId(assignment);
        key.setOperation(operation);
        key.setRequestId(input.getRequestId());
        key.setOfferId(input.getOfferId());
        key.setOccupationId(input.getOccupationId());
        key.setVersion(input.getExpectedVersion() + 1);
        key.setEvidence(input.getEvidence());
        key.setRecordedAt(Instant.now());
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(COMMAND.writeValueAsBytes(input));
            key.setContentDigest(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException | JsonProcessingException e) {
            throw new IllegalStateException("无法核对录用请求", e);
        }
        return key;
    }

    private static void one(int count) {
        if (count != 1) throw new IllegalStateException("办理记录不一致");
    }

    private static ApiResponse<OfferActionVO> receipt(OfferActionEntity key) {
        return ApiResponse.ok(new OfferActionVO(key.getOfferId(), key.getVersion(), key.getOccupationId()));
    }

    private static ApiResponse<OfferActionVO> conflict() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "请刷新核对办理状态、占用轮次和日期");
    }

    private static ApiResponse<OfferActionVO> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }
}
