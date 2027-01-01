package org.openats.modules.application.service;

import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ContactReviewDTO.*;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.ContactReviewMapper;
import org.openats.modules.application.mapper.ContactReviewMapper.Case;
import org.openats.modules.application.mapper.PrivacyMapper.Target;
import org.openats.modules.notification.api.PortalMail;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.openats.modules.application.service.PortalService.*;

@Service
@Transactional
@RequiredArgsConstructor
public class ContactReviewService {
    private final ContactReviewMapper mapper;
    private final CurrentStaff staff;
    private final ApplicationMapper applications;
    private final ApplicationAccess jobs;
    private final OpeningAccess grants;
    private final PrivacyAccessService privacy;
    private final PortalService portal;
    private final PortalMail mail;
    @Value("${openats.portal.manual-review:false}") private boolean enabled;

    @Value("${openats.portal.enabled:true}") private boolean portalEnabled=true;
    @Value("${openats.portal.mail-enabled:true}") private boolean mailEnabled=true;

    private boolean available() { return enabled && portalEnabled && mailEnabled; }

    public record Pending(long applicationId,long version,String basis) {}

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    public ApiResponse<String> start(Start input) {
        if (!available() || !staff.has("application:query")) return denied();
        mapper.expire();
        var scope=jobs.applicationScope(applications.opening(input.applicationId()),ApplicationAccess.Operation.REGISTER);
        if (scope==null || scope.restricted() || !scope.contact()) return denied();
        var row=mapper.lock(input.applicationId());
        if (row==null || !scope.companyId().equals(row.companyId()) || !scope.assignmentId().equals(row.owner()))
            return denied();
        var address=input.email().toLowerCase(Locale.ROOT);
        if (!validAddress(address)) return invalid();
        var ticket=token();
        if (mapper.start(row.accessId(),scope.actorId(),row.owner(),address,digest(ticket),input.basis())!=1)
            return ApiResponse.userErrorParam("已有复核申请或邮箱未变化");
        return ApiResponse.ok(ticket);
    }

    private boolean reviewer(Case row,Long actor) {
        if (actor==null || actor.equals(row.actor())) return false;
        var scope=privacy.scope(row.companyId(),actor);
        return scope.menu().test("privacy:query") && scope.grant(
            new Target(row.applicationId(),row.departmentId(),false,"ACTIVE",null),"REVIEW",null)!=null;
    }

    private boolean active(Case row) {
        return grants.grants(row.companyId(),row.actor()).stream().anyMatch(g -> g.id().equals(row.owner())
                && g.permits(row.departmentId(),"APPLICATION_REGISTER") && g.actions().contains("APPLICATION_READ")
                && g.fields().contains("CONTACT"));
    }

    public ApiResponse<List<Pending>> queue(ListInput input) {
        if (!available() || !staff.has("privacy:query")) return denied();
        mapper.expire();
        return ApiResponse.ok(mapper.queue(input.companyId()).stream()
            .filter(row -> reviewer(row,staff.currentStaffId()) && active(row))
            .map(row -> new Pending(row.applicationId(),row.version(),row.basis())).toList());
    }

    public ApiResponse<Void> decide(Decision input) {
        var actor=staff.currentStaffId();
        if (!available() || actor==null) return denied();
        var row=mapper.lock(input.applicationId());
        if (row==null || !input.companyId().equals(row.companyId()) || !reviewer(row,actor)
                || !row.live() || !"PENDING".equals(row.state()) || row.version()!=input.version()
                || !active(row) || mapper.decide(row,actor,input.approve())!=1) return denied();
        return ApiResponse.ok();
    }

    public ApiResponse<String> claim(Claim input,String ip) {
        if (!available() || portal.limited("contactClaim",ip,25)) return invalid();
        var row=mapper.ticket(digest(input.ticket()));
        if (row==null || !active(row) || !reviewer(row,row.reviewer())) return invalid();
        if (input.proof()==null) {
            if (portal.limited("mail",row.address(),8)) return invalid();
            var proof=token();
            if (mapper.challenge(row.accessId(),digest(proof))!=1) return invalid();
            if (!mail.deliver(row.address(),"确认新联系邮箱",proof)) {
                mapper.challenge(row.accessId(),null);
                return ApiResponse.userErrorParam("无法投递核验邮件，请联系招聘人员核实");
            }
            return ApiResponse.ok();
        }
        if (!digest(input.proof()).equals(row.proof()) || mapper.prepare(row.accessId())!=1) return invalid();
        return portal.rotateContact(mapper.access(row.accessId()));
    }
}
