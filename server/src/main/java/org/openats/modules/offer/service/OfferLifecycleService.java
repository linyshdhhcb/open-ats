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
public class OfferLifecycleService {
    private final CurrentStaff identity;
    private final org.openats.modules.organization.api.EmployeeDirectory directory;
    private final OpeningAccess access;
    private final OfferTerms terms;
    private final DraftAccess applications;
    private final OfferMapper mapper;
    private final OfferService offers;
    private final OfferCatalog catalog;
    private static final ObjectMapper json=new ObjectMapper();

    @org.springframework.scheduling.annotation.Scheduled(initialDelay=60000,fixedDelay=60000)
    @Transactional
    public void expire() { mapper.expire(); }

    @Transactional
    public ApiResponse<?> handle(OfferFollowupDTO input, boolean settle) {
        var actor = identity.currentStaffId();
        var ref = mapper.find(input.getOfferId());
        String op = input.getOperation();
        if (actor==null || ref==null || settle!="RELEASE".equals(op)) return denied();
        Long company=ref.getCompanyId(), dept=ref.getDepartmentId();
        if (!access.lockForWrite(company,dept,actor,actor)) return denied();
        var seats=terms.terms(List.of(ref.getSeatId()),true);
        if (seats.size()!=1 || !applications.lockForDisposition(company,ref.getApplicationId())
                || mapper.lock(ref.getOfferId())==null) return denied();
        var seat=seats.get(0);
        var row=mapper.find(ref.getOfferId());
        var priorDuty=terms.priorDuties(company,List.of(row.getOfferId())).get(row.getOfferId());
        if (priorDuty!=null && (!settle || !priorDuty.allows(seat.assignmentId()))) return denied();
        boolean correct="CORRECT".equals(op);
        if (correct && !identity.has("offer:create")) return denied();
        if (!actor.equals(seat.ownerId()) || !company.equals(seat.companyId()) || !dept.equals(seat.departmentId())
                || access.grants(company,actor).stream().noneMatch(g -> !g.manager() && g.id().equals(seat.assignmentId())
                && g.permits(dept,settle?"OFFER_RELEASE":"OFFER_ISSUE") && g.actions().contains("OFFER_READ")
                && (!seat.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"))
                && (!correct || g.actions().containsAll(List.of("OFFER_CREATE","SALARY_WRITE")) && g.fields().contains("SALARY"))))
            return denied();
        String digest;
        try {
            digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(input)));
        } catch (NoSuchAlgorithmException | JsonProcessingException ex) { throw new IllegalStateException(ex); }
        var prior=mapper.followup(row.getOfferId(),actor,input.getRequestId());
        if (prior!=null) return digest.equals(prior.requestDigest()) ? ApiResponse.ok(prior.resultVersion()) : conflict();
        var now=mapper.now();
        String state=row.getDispatchState();
        var claim=new OfferTerms.Claim(company,row.getSeatId(),row.getOfferId(),row.getOriginalContent(),row.getOccupationId(),now);
        if (!input.getExpectedVersion().equals(row.getVersion()) || !input.getOccupationId().equals(row.getOccupationId())
                || !input.getContentVersion().equals(row.getContentVersion()) || !input.getIssueSeq().equals(row.getIssueSeq())
                || !terms.active(claim) || !("ISSUED".equals(row.getStatus()) || settle && "ABANDONED".equals(state)))
            return conflict();
        boolean live=OfferActionService.live(row,now);
        switch (op) {
            case "WITHDRAW" -> {
                if (!live && !row.correcting()) return conflict();
                mapper.supersede(row.getOfferId());
                one(mapper.dispatchState(row,"WITHDRAWN"));
            }
            case "CORRECT" -> {
                var pay=input.getReplacement();
                if (!input.isUnsignedVerified() || pay==null || (!live && !row.correcting())
                        || applications.withdrawalPending(company,row.getApplicationId())) return conflict();
                try {
                    row.setAgreedDate(pay.getAgreedDate()==null?null:LocalDate.parse(pay.getAgreedDate()));
                    java.util.Currency.getInstance(pay.getCurrency());
                } catch (DateTimeException | IllegalArgumentException ex) { return conflict(); }
                row.setAmount(new java.math.BigDecimal(pay.getAmount()));
                row.setCurrency(pay.getCurrency());
                row.setPeriod(pay.getPeriod());
                if (row.getAmount().signum()<=0 || !catalog.prepare(row,pay)) return conflict();
                row.setContentVersion(row.getContentVersion()+1);
                row.setDraftVersion(row.getVersion()+1);
                row.setCreatedBy(actor);
                row.setRevisionRequest(input.getRequestId());
                mapper.supersede(row.getOfferId());
                one(mapper.content(row));
                one(mapper.dispatchState(row,"EDITING"));
            }
            case "NOTIFY" -> {
                if (!"EDITING".equals(state)) return conflict();
                one(mapper.dispatchState(row,"NOTIFIED"));
            }
            case "RESEND" -> {
                var rule=offers.preview(seat);
                if (!"NOTIFIED".equals(state) || rule==null || !rule.getVersion().equals(input.getRuleVersion())
                        || OfferService.changed(row,seat,directory.lockDepartmentName(dept))
                        || terms.frozen(row.getSeatId()) || !offers.authorized(row,rule,true)
                        || applications.withdrawalPending(company,row.getApplicationId())) return conflict();
                row.setRuleVersion(rule.getVersion());
                row.setApprovalMode(rule.getApprovalMode());
                row.setCreatedBy(actor);
                row.setIssuedAt(now);
                one(mapper.dispatchState(row,"REPLACED"));
                one(mapper.dispatch(row,row.getIssueSeq()+1,input.getRequestId()));
            }
            case "RELEASE" -> {
                if (!List.of("EXPIRED","WITHDRAWN","ABANDONED").contains(state)) return conflict();
                terms.settle(claim,false);
                applications.transition(new DraftAccess.Transition(company,row.getApplicationId(),actor,seat.assignmentId(),
                        "ABANDONED".equals(state)?"PENDING_ARRIVAL":"WAIT_RESPONSE","OFFER_CLOSED",now,now));
                one(mapper.dispatchState(row,"RELEASED"));
            }
            case "DISPUTE" -> { /* Evidence only. */ }
            default -> { return conflict(); }
        }
        one(mapper.bump(row));
        one(mapper.event(row,actor,input.getRequestId(),op,input.getEvidence(),digest));
        return ApiResponse.ok(row.getVersion()+1);
    }

    private static void one(int count) {
        if (count != 1) throw new IllegalStateException("办理记录不一致");
    }

    private static ApiResponse<OfferActionVO> conflict() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "请刷新核对办理状态、占用轮次和日期");
    }

    private static ApiResponse<OfferActionVO> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }
}
