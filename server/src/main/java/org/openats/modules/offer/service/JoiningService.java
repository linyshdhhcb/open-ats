package org.openats.modules.offer.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.DraftAccess;
import org.openats.modules.application.api.Joining;
import org.openats.modules.offer.entity.OfferEntity;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.opening.api.OfferTerms;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class JoiningService implements Joining {
    private final CurrentStaff identity;
    private final OfferMapper mapper;
    private final OfferTerms terms;
    private final DraftAccess applications;
    private final OpeningAccess access;

    @Override
    public Plan plan(Long application) { var row=application==null ? null : mapper.plan(application); return row==null ? null : row.view(); }

    @Override
    @Transactional
    public boolean apply(Long company,Long application,Long accessId,Command input) {
        var ref=mapper.find(input.offerId());
        if (ref==null || !company.equals(ref.getCompanyId()) || !application.equals(ref.getApplicationId())
                || accessId==null) return false;
        var row=lock(ref,null,input.version());
        return row!=null && change(row,input,null,accessId);
    }

    @Transactional
    public ApiResponse<?> handle(Command input) {
        var actor=identity.currentStaffId();
        var ref=mapper.find(input.offerId());
        if (actor==null || ref==null) return denied();
        var row=lock(ref,actor,input.version());
        if (row==null) return denied();
        if ("DOWNLOAD".equals(input.operation())) {
            if (input.revision()==null || !identity.has("application:download")) return denied();
            String file=mapper.document(row.getOnboardingId(),input.revision());
            if (file==null) return denied();
            one(mapper.joiningEvent(row,input,actor,null,null));
            return ApiResponse.ok(file);
        }
        return change(row,input,actor,null) ? ApiResponse.ok(row.getVersion()+1) : denied();
    }

    OfferEntity lock(OfferEntity ref,Long actor,Long version) {
        Long company=ref.getCompanyId(),dept=ref.getDepartmentId();
        if (actor!=null && !access.lockForWrite(company,dept,actor,actor)) return null;
        var seats=terms.terms(List.of(ref.getSeatId()),true);
        if (seats.size()!=1 || !applications.lockForDisposition(company,ref.getApplicationId())
                || mapper.lock(ref.getOfferId())==null || applications.withdrawalPending(company,ref.getApplicationId())) return null;
        var seat=seats.get(0);
        if (!company.equals(seat.companyId()) || !dept.equals(seat.departmentId()) || !"OCCUPIED".equals(seat.status())) return null;
        if (actor!=null && (!actor.equals(seat.ownerId()) || access.grants(company,actor).stream().noneMatch(g ->
                !g.manager() && g.id().equals(seat.assignmentId()) && g.permits(dept,"OFFER_ARRIVAL")
                && g.actions().contains("OFFER_READ") && (!seat.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")))))
            return null;
        var duty=terms.priorDuties(company,List.of(ref.getOfferId())).get(ref.getOfferId());
        if (duty!=null && !duty.allows(seat.assignmentId())) return null;
        var row=mapper.find(ref.getOfferId());
        return version.equals(row.getVersion()) && "PENDING_ARRIVAL".equals(row.getWorkStatus())
                && terms.active(new OfferTerms.Claim(company,row.getSeatId(),row.getOfferId(),row.getOriginalContent(),
                row.getOccupationId(),mapper.now())) ? row : null;
    }

    private boolean change(OfferEntity row,Command c,Long actor,Long accessId) {
        var p=plan(row.getApplicationId());
        if (p==null || !row.getOfferId().equals(p.offerId())) return false;
        boolean staff=actor!=null;
        LocalDate today=mapper.now().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
        boolean dated=c.date()!=null && !c.date().isBefore(today);
        boolean allowed=switch(c.operation()) {
            case "CONFIRM" -> !staff && p.plannedDate()!=null && !p.planConfirmed() && p.requestedDate()==null;
            case "DELAY" -> !staff && dated && p.requestedDate()==null && p.plannedDate()!=null && c.date().isAfter(p.plannedDate());
            case "ABANDON","UPLOAD" -> !staff;
            case "PLAN" -> staff && dated && p.plannedDate()==null;
            case "APPROVE","DECLINE" -> staff && p.requestedDate()!=null;
            case "VERIFY" -> staff && identity.has("application:download") && !p.materialVerified() && Integer.valueOf(p.materialRevision()).equals(c.revision()) && p.materialRevision()>0;
            default -> false;
        };
        if (!allowed) return false;
        byte[] pdf=null;
        if ("UPLOAD".equals(c.operation())) {
            if (c.pdf()==null) return false;
            try {
                pdf=Base64.getDecoder().decode(c.pdf());
                if (pdf.length<8 || pdf.length>10485760 || !new String(pdf,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) return false;
                try (var doc=org.apache.pdfbox.Loader.loadPDF(pdf)) {
                    if (doc.isEncrypted() || doc.getNumberOfPages()<1 || doc.getNumberOfPages()>100) return false;
                }
            } catch (java.io.IOException | IllegalArgumentException e) { return false; }
        }
        one(mapper.joiningEvent(row,c,actor,accessId,pdf));
        one(mapper.updatePlan(row,c));
        if ("ABANDON".equals(c.operation())) one(mapper.dispatchState(row,"ABANDONED"));
        one(mapper.bump(row));
        return true;
    }

    private static void one(int count) {
        if (count!=1) throw new IllegalStateException("入职记录已变化");
    }

    private static ApiResponse<?> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
}
