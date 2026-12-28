package org.openats.modules.application.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ReferralDTO.*;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.mapper.ReferralMapper;
import org.openats.modules.application.mapper.ReferralMapper.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.PublicOpenings;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ReferralService {
    private final ReferralMapper mapper;
    private final CurrentStaff staff;
    private final PublicOpenings publication;
    private final ApplicationAccess openings;
    private final OpeningAccess access;
    private final ApplicationService intake;

    public record Home(List<PublicOpenings.Job> jobs, List<Progress> mine) {}
    public record Work(Row row, List<Entry> entries, boolean verify, boolean decide, boolean finance) {}

    private Long actor() { return staff.currentStaffId(); }
    private static <T> ApiResponse<T> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    private static <T> ApiResponse<T> invalid() { return ApiResponse.userErrorParam("状态已变化或办理条件不满足，请刷新核对"); }

    public ApiResponse<Home> home() {
        return ApiResponse.ok(new Home(publication.referralJobs(actor()),mapper.mine(actor())));
    }

    public ApiResponse<Long> submit(Lead input) {
        var company = publication.acceptingCompany(input.publication());
        if (company==null || publication.intake(company,input.publication(),true)==null) return invalid();
        var id = mapper.submit(actor(),input);
        return id==null ? denied() : ApiResponse.ok(id);
    }

    private boolean canVerify(Row r) {
        if (!staff.has("referral:verify") || !staff.has("application:register") || !staff.has("application:query")
                || actor().equals(r.employee())) return false;
        var scope = openings.applicationScope(r.opening(),ApplicationAccess.Operation.MATERIAL);
        return scope!=null && scope.contact() && !scope.restricted() && scope.actions().contains("APPLICATION_REGISTER");
    }

    private boolean independent(Row r, String permission) {
        return r.application()!=null && staff.has(permission) && !mapper.participant(r.application(),actor())
            && access.grants(r.company(),actor()).stream().anyMatch(g -> !g.manager()
                && g.permits(r.department(),"APPLICATION_READ") && g.fields().contains("CONTACT"));
    }

    public ApiResponse<List<Work>> queue() {
        var items = new ArrayList<Work>();
        for (Row r:mapper.rows(null)) {
            boolean verify = canVerify(r);
            boolean decide = independent(r,"referral:decide");
            boolean finance = independent(r,"referral:finance");
            if (verify || decide || finance)
                items.add(new Work(r,finance ? mapper.entries(r.application()) : List.of(),verify,decide,finance));
        }
        return ApiResponse.ok(items);
    }

    private Row find(Long id) { return mapper.rows(id).stream().findFirst().orElse(null); }

    public ApiResponse<Void> verify(Verify input) {
        var r = find(input.id());
        if (r==null || !canVerify(r)) return denied();
        var scope = openings.applicationScope(r.opening(),ApplicationAccess.Operation.REGISTER);
        r = find(input.id());
        if (scope==null || r==null || !canVerify(r)) return denied();
        if (!"PENDING".equals(r.status())) return invalid();
        if (!input.accepted()) {
            mapper.verify(input,actor(),null,"DECLINED",null);
            return ApiResponse.ok();
        }
        if (r.expired() || !scope.accepting() || publication.acceptingCompany(r.publication())==null) return invalid();
        Long app = input.application();
        if (app==null) {
            if (input.resume()==null || input.resume().isBlank()) return ApiResponse.userErrorParam("请提供已核实的简历正文");
            if (mapper.conflicts(r.opening(),r.email()) && !Boolean.TRUE.equals(input.separate()))
                return ApiResponse.userErrorParam("同岗已有相同邮箱，请核实应聘号或确认不同人");
            var form = new RegisterDTO();
            form.setRequestId("referral-"+r.id());
            form.setOpeningId(r.opening());
            form.setName(r.name());
            form.setEmail(r.email());
            form.setResumeText(input.resume());
            form.setBodyFormat("MARKDOWN");
            form.setIntentConfirmed(true);
            form.setSourceCode("REFERRAL");
            form.setEvidenceRef(input.evidence());
            form.setPrecision("DATE");
            form.setAppliedDate(LocalDate.now(ZoneId.of("Asia/Shanghai")));
            var receipt = intake.register(form);
            if (receipt.getData()==null) return invalid();
            app = receipt.getData().applicationId();
            mapper.verify(input,actor(),app,"CONFIRMED",null);
            mapper.decide(app,1,r.id(),false,"首次确认",actor());
        } else {
            if (!mapper.sameOpening(app,r.opening())) return denied();
            var initial = mapper.first(app);
            if (initial==null || !initial.protectedNow() || !mapper.entries(app).isEmpty()) {
                mapper.verify(input,actor(),app,"EXISTING",null);
            } else {
                mapper.verify(input,actor(),app,"CONFIRMED",initial.confirmed());
                if (!initial.employee().equals(r.employee()))
                    mapper.decide(app,initial.version()+1,initial.winner(),true,"同岗多名推荐人",actor());
            }
        }
        return ApiResponse.ok();
    }

    private Row locked(Long id, String permission) {
        var r = find(id);
        if (r==null || !independent(r,permission) || !access.lockForWrite(r.company(),r.department(),actor(),actor())
                || mapper.lock(id)==null) return null;
        r = find(id);
        return r!=null && independent(r,permission) ? r : null;
    }

    public ApiResponse<Void> decide(Decision input) {
        var r = locked(input.id(),"referral:decide");
        if (r==null) return denied();
        if (!r.disputed() || !"CONFIRMED".equals(r.status()) || r.version()!=input.version()) return invalid();
        mapper.decide(r.application(),r.version()+1,r.id(),false,input.reason(),actor());
        return ApiResponse.ok();
    }

    public ApiResponse<Void> reward(Reward input) {
        var r = locked(input.id(),"referral:finance");
        if (r==null) return denied();
        if (r.disputed() || !r.id().equals(r.winner()) || input.version()!=r.version()) return invalid();
        var entries = mapper.entries(r.application());
        for (var e:entries) {
            if (e.amount().compareTo(input.amount())!=0 || !e.currency().equals(input.currency())) return invalid();
            if (e.action().equals(input.action())) return e.receipt().equals(input.receipt()) ? ApiResponse.ok() : invalid();
        }
        boolean valid = switch (input.action()) {
            case "ELIGIBLE" -> r.arrived() && entries.isEmpty() && input.amount().signum()>0;
            case "DENIED" -> !r.arrived() && mapper.ended(r.application()) && entries.isEmpty() && input.amount().signum()==0;
            case "PAID" -> r.arrived() && entries.size()==1 && "ELIGIBLE".equals(entries.get(0).action());
            case "REVERSED" -> entries.size()==2 && "PAID".equals(entries.get(1).action());
            default -> false;
        };
        return valid && mapper.record(input,r.application(),actor())==1 ? ApiResponse.ok() : invalid();
    }
}
