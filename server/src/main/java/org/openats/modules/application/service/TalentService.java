package org.openats.modules.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.TalentDTO.*;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.TalentMapper;
import org.openats.modules.application.mapper.TalentMapper.*;
import org.openats.modules.candidate.api.CandidateMaterials;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class TalentService {
    private final TalentMapper pool;
    private final CurrentStaff staff;
    private final ApplicationAccess openings;
    private final OpeningAccess recruiting;
    private final ApplicationMapper applications;
    private final ApplicationService intake;
    private final CandidateMaterials materials;

    public record Card(Long id, String name, boolean mine, boolean favorite, String category, List<String> tags, Instant untilAt) {}
    public record Detail(Card card, Long department, String text, String email, String source, LocalDate appliedDate,
                         boolean download, List<Share> shares, List<Invite> history) {}

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private Long actor() { return staff.currentStaffId(); }

    private boolean owner(Member m) { return m.owner().equals(actor()); }

    private boolean eligible(Member m, Long employee) {
        return !m.owner().equals(employee) && recruiting.grants(m.company(),employee).stream()
            .anyMatch(g -> g.permits(m.department(),"APPLICATION_READ") && g.actions().contains("RESUME_READ")
                && g.fields().contains("CONTACT") && (!m.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")));
    }

    private boolean visible(Member m) {
        if (!staff.has("application:query")) return false;
        boolean active = recruiting.grants(m.company(),m.owner()).stream().anyMatch(g ->
            g.id().equals(m.assignment()) && g.permits(m.department(),"APPLICATION_READ")
                && g.actions().containsAll(List.of("OPENING_READ","RESUME_READ","RESUME_REUSE","APPLICATION_REGISTER"))
                && g.fields().contains("CONTACT") && (!m.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")));
        return active && (owner(m) || eligible(m,actor()));
    }

    private boolean lockPurpose(Long application) {
        // An offline decision may have no portal account. Keep the same lock order in both channels.
        pool.lockPortal(application);
        return pool.lockSubject(application)!=null;
    }

    private Member get(Long id, boolean mine) {
        Long application = pool.application(id);
        if (application == null || !lockPurpose(application) || pool.lock(id)==null) return null;
        return pool.members(actor(),null,id).stream().filter(m -> !mine || owner(m)).filter(this::visible).findFirst().orElse(null);
    }

    private Card card(Member m, String name) {
        boolean mine = owner(m);
        return new Card(m.id(),name,mine,m.favorite(),mine ? m.category() : null,
            mine && !m.tags().isEmpty() ? List.of(m.tags().split(",")) : List.of(),m.untilAt());
    }

    public ApiResponse<List<Card>> list(Query q) {
        var rows = pool.members(actor(),q.company(),null).stream().filter(this::visible).toList();
        var snapshots = materials.snapshots(q.company(),rows.stream().map(Member::resume).distinct().toList(),false);
        return ApiResponse.ok(rows.stream().map(m -> card(m,snapshots.get(m.resume()).name())).toList());
    }

    private boolean downloadAllowed(Member m) {
        return staff.has("application:download") && (owner(m) || m.downloadable());
    }

    public ApiResponse<Detail> detail(Key q) {
        var m = get(q.id(),false);
        if (m==null) return denied();
        var s = materials.snapshots(m.company(),List.of(m.resume()),true).get(m.resume());
        boolean mine = owner(m);
        return ApiResponse.ok(new Detail(card(m,s.name()),mine ? m.department() : null,s.resumeText(),
            mine ? m.email() : null,mine ? m.sourceName() : null,mine ? m.appliedDate() : null,
            s.attached() && downloadAllowed(m),mine ? pool.shares(q.id()) : List.of(),mine ? pool.history(q.id()) : List.of()));
    }

    public ApiResponse<String> download(Key q) {
        var m = get(q.id(),false);
        if (m==null || !downloadAllowed(m)) return denied();
        var data = materials.original(m.company(),m.resume(),true);
        return data==null ? denied() : ApiResponse.ok(data);
    }

    private String tags(Labels input) {
        return String.join(",",input.tags().stream().map(String::strip).distinct().toList());
    }

    public ApiResponse<Void> add(Labels input) {
        var scope = openings.applicationScope(applications.opening(input.id()),Operation.MATERIAL);
        if (scope==null || scope.restricted() || !scope.contact() || !scope.reuse()
                || !scope.actions().contains("APPLICATION_REGISTER") || !staff.has("application:query")) return denied();
        if (!lockPurpose(input.id())) return ApiResponse.userErrorParam("请先取得本次应聘的人才储备授权");
        var src = pool.source(input.id());
        if (src==null || !src.company().equals(scope.companyId())) return denied();
        return pool.add(src,actor(),input.category().strip(),tags(input))==1
            ? ApiResponse.ok() : ApiResponse.userErrorParam("该候选人已在私库中");
    }

    public ApiResponse<Void> classify(Labels input) {
        if (get(input.id(),true)==null) return denied();
        pool.classify(input.id(),input.category().strip(),tags(input));
        return ApiResponse.ok();
    }

    public ApiResponse<Void> favorite(Star input) {
        if (get(input.id(),false)==null) return denied();
        pool.favorite(input.id(),actor(),input.value());
        return ApiResponse.ok();
    }

    public ApiResponse<Void> share(ShareInput input) {
        var m = get(input.id(),true);
        if (m==null || !eligible(m,input.employee()) || input.download() && !downloadAllowed(m)) return denied();
        return pool.share(input.id(),input.employee(),input.until(),input.download())==1 ? ApiResponse.ok() : denied();
    }

    public ApiResponse<Void> unshare(Remove input) {
        if (get(input.id(),true)==null || actor().equals(input.employee())) return denied();
        pool.unshare(input.id(),input.employee());
        return ApiResponse.ok();
    }

    private ApplicationAccess.Scope target(Member m, Long opening) {
        var scope = openings.applicationScope(opening,Operation.REGISTER);
        return scope!=null && !scope.restricted() && scope.companyId().equals(m.company())
                && scope.contact() && scope.reuse() && scope.accepting() ? scope : null;
    }

    public ApiResponse<Void> invite(Plan input) {
        var m = get(input.id(),true);
        if (m==null || target(m,input.opening())==null) return denied();
        pool.expire(input.id());
        return pool.invite(input.id(),input.opening(),input.until())==1 ? ApiResponse.ok()
            : ApiResponse.userErrorParam("已有待处理邀约或期限已过");
    }

    public ApiResponse<Void> verify(Verify input) {
        var m = get(input.id(),true);
        if (m==null) return denied();
        var latest = pool.history(m.id()).stream().findFirst().orElse(null);
        if (latest==null || !latest.id().equals(input.invite()) || target(m,latest.opening())==null) return denied();
        return pool.verify(input.id(),input.invite(),input.accepted() ? "ACCEPTED" : "DECLINED",input.evidence().strip())==1
            ? ApiResponse.ok() : ApiResponse.userErrorParam("邀约已处理或过期");
    }

    public ApiResponse<Long> convert(Convert input) {
        var m = get(input.id(),true);
        if (m==null) return denied();
        var invite = pool.history(m.id()).stream().filter(i -> i.id().equals(input.invite())).findFirst().orElse(null);
        if (invite==null) return denied();
        var scope = target(m,invite.opening());
        if (scope==null) return denied();
        if (invite.result()!=null) return ApiResponse.ok(invite.result());
        if (!"ACCEPTED".equals(invite.status())) return ApiResponse.userErrorParam("请先核实有效的投递意向");
        Long result = pool.existing(m.candidate(),invite.opening());
        if (result==null) {
            var receipt = intake.acceptTalent(scope,m,invite);
            if (receipt.getData()==null) {
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return ApiResponse.userErrorParam("请检查材料和职位收件状态");
            }
            result = receipt.getData().applicationId();
        }
        if (pool.finish(m.id(),invite.id(),result)!=1) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ApiResponse.userErrorParam("邀约已过期");
        }
        return ApiResponse.ok(result);
    }
}
