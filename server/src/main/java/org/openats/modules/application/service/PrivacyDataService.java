package org.openats.modules.application.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PrivacyDTO.*;
import org.openats.modules.application.entity.PrivacyEntity;
import org.openats.modules.application.mapper.*;
import org.openats.modules.application.mapper.PrivacyMapper.Target;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PrivacyDataService {
    private final PrivacyDataMapper data;
    private final PrivacyMapper requests;
    private final PortalMapper portal;
    private final TalentMapper talent;
    private final CurrentStaff staff;
    private final PrivacyAccessService access;
    private final OpeningAccess recruiting;

    private static final Map<String,String> NOTICES = PortalService.PURPOSE_NOTICES;

    private Grant policyGrant(PrivacyAccessService.Scope scope) {
        if (!scope.menu().test("privacy:policy")) return null;
        return scope.grants().stream().filter(g -> g.manager() && g.department()==null
                && g.actions().contains("PRIVACY_POLICY")).findFirst().orElse(null);
    }

    List<PrivacyDataMapper.Rule> rules(Long company, PrivacyAccessService.Scope scope) {
        return policyGrant(scope)==null ? List.of() : data.rules(company);
    }

    ApiResponse<?> policy(Policy input, String digest) {
        Long company=input.getCompanyId(), actor=staff.currentStaffId(), dept=data.department(company);
        if (dept==null || input.getBasis()==null || !recruiting.lockForWrite(company,dept,actor,actor))
            return PrivacyService.denied();
        var grant=policyGrant(access.scope(company,actor));
        if (grant==null) return PrivacyService.denied();
        var prior=data.prior(company,actor,input.getCommandId());
        if (prior!=null) return prior.digest().equals(digest) ? ApiResponse.ok(prior.id()) : PrivacyService.conflict();
        var version=data.rules(company).stream().filter(r -> r.outcome().equals(input.getOutcome())
                && r.purpose().equals(input.getPurpose())).mapToInt(PrivacyDataMapper.Rule::revision).max().orElse(0);
        if (input.getVersion()!=version || "DRAFT".equals(input.getOutcome()) && !Set.of("SUBMITTED","CREATED").contains(input.getAnchor())
                || !"DRAFT".equals(input.getOutcome()) && "SUBMITTED".equals(input.getAnchor())
                || "ACTIVE".equals(input.getOutcome()) && "TERMINAL".equals(input.getAnchor())) return PrivacyService.conflict();
        data.disable(input);
        return ApiResponse.ok(data.publish(input,actor,grant.id(),digest));
    }

    long latest(PrivacyEntity row) { return data.latest(row); }

    private boolean changePurpose(PrivacyEntity row, Execution input, Grant grant) {
        String purpose=row.getPurpose();
        boolean allow="CONSENT".equals(row.getRequestType());
        if (row.getApplicationId()==null || !NOTICES.containsKey(purpose) || !NOTICES.get(purpose).equals(input.getNotice())
                || input.getExpectedEvent()==null || input.getExpectedEvent()!=data.latest(row)
                || allow && (portal.withdrawal(row.getApplicationId())!=null
                    || !"ACTIVE".equals(portal.purposeState(row.getApplicationId(),purpose)))) return false;
        if (data.choice(row,grant.id(),allow ? "GRANT":"REVOKE",purpose,input.getNotice(),input.getBasis())!=1) return false;
        if (!allow && "TALENT".equals(purpose)) talent.revoke(row.getApplicationId());
        if (!allow && "INTERVIEW_CONTACT".equals(purpose)) {
            portal.stopContact(row.getApplicationId());
            if (data.unknown(row.getApplicationId())) return recheck(row,input);
        }
        row.setStatus("DONE");
        return true;
    }

    private static boolean recheck(PrivacyEntity row, Execution input) {
        Instant next = input.getRecheckAt()!=null ? input.getRecheckAt() : row.getDueAt();
        if (row.getRetainUntil()!=null && row.getRetainUntil().isAfter(Instant.now())
                && row.getRetainUntil().isBefore(next)) next=row.getRetainUntil();
        row.setRecheckAt(next);
        row.setStatus("RECHECK");
        return true;
    }

    boolean execute(PrivacyEntity row, Target target, Execution input, Grant grant, Long actor, String digest) {
        if ("ERASED".equals(target.state()) || row.getVerifiedAt()==null) return false;
        boolean purposeOnly = !"APPLICATION".equals(row.getPurpose());
        String state = purposeOnly ? portal.purposeState(row.getApplicationId(),row.getPurpose()) : target.state();
        if ("ERASED".equals(state)) return false;
        boolean active="ACTIVE".equals(state);
        switch (row.getRequestType()) {
            case "CONSENT","WITHDRAW" -> { return active && "ACTIVE".equals(target.state()) && changePurpose(row,input,grant); }
            case "ACCESS","COPY" -> {
                if (!active || !grant.fields().contains("CONTACT") || !row.getAvailableUntil().isAfter(Instant.now())) return false;
                String content=data.personalCopy(row);
                if (content==null) return false;
                row.setCopyDigest(PortalService.digest(content));
                row.setStatus("READY");
                return true;
            }
            case "CORRECT" -> {
                if (!active || row.getApplicationId()==null || !grant.fields().contains("CONTACT")
                        || input.getName()==null && input.getPhone()==null && input.getEmail()==null
                        || input.getName()!=null && input.getName().isBlank()
                        || input.getEmail()!=null && !PortalService.validAddress(input.getEmail())
                        || input.getPhone()!=null && input.getPhone().chars().noneMatch(Character::isDigit)
                        || requests.lockCandidate(row.getCompanyId(),data.candidate(row.getApplicationId()))==null
                        || requests.correct(row,input,actor,grant.id(),UUID.randomUUID().toString())!=1) return false;
                data.invalidateCopies(row);
            }
            case "RESTORE" -> {
                if (active || !data.restorable(row)) return false;
                if (purposeOnly) {
                    if (!"ACTIVE".equals(target.state())) return false;
                    purposeEvent(row,input,grant,actor,"ACTIVE",digest);
                } else if (row.getCandidateId()!=null) {
                    if (data.master(row,"ACTIVE")!=1) return false;
                } else data.restrict(row,"ACTIVE",PortalService.digest(PortalService.token()));
            }
            case "RESTRICT","ERASE" -> { return retention(row,input,grant,actor,digest,active); }
            default -> { return false; }
        }
        row.setStatus("DONE");
        return true;
    }

    private boolean retention(PrivacyEntity row, Execution input, Grant grant, Long actor, String digest, boolean active) {
        boolean purposeOnly=!"APPLICATION".equals(row.getPurpose());
        boolean profile=row.getCandidateId()!=null;
        Instant now=Instant.now();
        var period=data.period(row);
        if (period!=null && row.getRuleId()==null) {
            row.setRuleId(period.rule());
            row.setRetainUntil(period.expires());
            row.setRestoreUntil(now.plus(period.recovery(),ChronoUnit.DAYS));
        }
        if (active) {
            if (purposeOnly) {
                if ("TALENT".equals(row.getPurpose())) talent.revoke(row.getApplicationId());
                else portal.stopContact(row.getApplicationId());
                if (data.activePurposes(row).contains(row.getPurpose())) data.choice(row,grant.id(),"REVOKE",
                        row.getPurpose(),NOTICES.get(row.getPurpose()),input.getBasis());
                purposeEvent(row,input,grant,actor,"RESTRICTED",digest);
            } else if (profile) {
                if (data.master(row,"RESTRICTED")!=1) return false;
            } else data.restrict(row,"RESTRICTED",PortalService.digest(PortalService.token()));
            data.invalidateCopies(row);
            if (!purposeOnly && row.getApplicationId()!=null) {
                portal.stopContact(row.getApplicationId());
                talent.revoke(row.getApplicationId());
                for (String purpose : data.activePurposes(row)) {
                    if (NOTICES.containsKey(purpose))
                        data.choice(row,grant.id(),"REVOKE",purpose,NOTICES.get(purpose),input.getBasis());
                }
            }
        }
        if (period==null || !period.enabled() || row.getRetainUntil()==null || data.competingRestriction(row)
                || profile && data.activeProfile(row)
                || !profile && !purposeOnly && (data.blocked(row) || !data.activePurposes(row).isEmpty() || data.otherRetention(row))
                || !"TALENT".equals(row.getPurpose()) && data.unknown(row.getApplicationId())) return recheck(row,input);
        if ("RESTRICT".equals(row.getRequestType())) {
            row.setStatus("DONE");
            return true;
        }
        if (active || !input.isPermanent() || now.isBefore(row.getRetainUntil()) || now.isBefore(row.getRestoreUntil())
                || !purposeOnly && data.deliveredExternally(row) && input.getExternalReceipt()==null) return recheck(row,input);
        if (purposeOnly) {
            data.erasePurpose(row);
            purposeEvent(row,input,grant,actor,"ERASED",digest);
            row.setStatus("DONE");
            return true;
        }
        if (profile) {
            if (data.master(row,"ERASED")!=1) return false;
            requests.event(row,actor,grant.id(),"PERMANENT","ERASED","PROFILE",row.getCandidateId().toString(),
                    input.getBasis(),input.getCommandId(),digest);
            row.setStatus("DONE");
            return true;
        }
        data.detachIntake(row);
        boolean failed=false;
        for (Long resume : data.resumes(row)) {
            String result=data.eraseResume(row.getCompanyId(),resume);
            requests.event(row,actor,grant.id(),"CLEAN",result,"RESUME",resume.toString(),
                    input.getBasis(),input.getCommandId(),digest);
            if (!"ERASED".equals(result)) failed=true;
        }
        for (Long event : data.documents(row)) {
            boolean erased=data.eraseDocument(event)==1;
            requests.event(row,actor,grant.id(),"CLEAN",erased ? "ERASED" : "FAILED","DOCUMENT",event.toString(),
                    input.getBasis(),input.getCommandId(),digest);
            if (!erased) failed=true;
        }
        if (failed) return recheck(row,input);
        data.eraseDetails(row);
        requests.event(row,actor,grant.id(),"PERMANENT","ERASED",row.getApplicationId()!=null ? "APPLICATION" : "DRAFT",
                String.valueOf(row.getApplicationId()!=null ? row.getApplicationId() : row.getAccessId()),
                input.getExternalReceipt()!=null ? input.getExternalReceipt() : input.getBasis(),input.getCommandId(),digest);
        row.setStatus("DONE");
        return true;
    }

    private void purposeEvent(PrivacyEntity row, Execution input, Grant grant, Long actor, String state, String digest) {
        requests.event(row,actor,grant.id(),"ERASED".equals(state) ? "PERMANENT" : "PURPOSE_STATE",
                state,"PURPOSE",row.getApplicationId().toString(),input.getBasis(),input.getCommandId(),digest);
    }

    /** Materialize only during an authorized request. There is no reusable URL or temporary archive. */
    String download(PrivacyEntity row, Target target) {
        if (!"ACTIVE".equals(target.state()) || !row.getAvailableUntil().isAfter(Instant.now())) return null;
        String content=data.personalCopy(row);
        return content!=null && PortalService.digest(content).equals(row.getCopyDigest()) ? content : null;
    }

    @Scheduled(initialDelay=60000,fixedDelay=60000)
    @Transactional
    public void expireCopies() {
        for (var row : data.expired()) {
            if (data.expire(row.getRequestId())!=1) throw new IllegalStateException("交付状态已变化");
            row.setVersion(row.getVersion()+1);
            row.setStatus("RECHECK");
            String key="expiry-"+row.getRequestId()+"-"+row.getVersion();
            requests.event(row,row.getHandlerId(),row.getHandlerAssignmentId(),"AUTO_EXPIRE","EXPIRED","COPY",
                    row.getRequestId().toString(),null,key,PortalService.digest(key));
        }
    }
}
