package org.openats.modules.application.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PrivacyDTO.*;
import org.openats.modules.application.entity.PrivacyEntity;
import org.openats.modules.application.mapper.PrivacyMapper;
import org.openats.modules.application.mapper.PrivacyMapper.Target;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.openats.modules.application.service.PrivacyAccessService.*;

@Service
@RequiredArgsConstructor
@Transactional
public class PrivacyService {
    private final CurrentStaff staff;
    private final OpeningAccess recruiting;
    private final PrivacyMapper mapper;
    private final PrivacyAccessService access;
    private final PrivacyDataService data;
    private static final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    public record Receipt(Long id, Long version, String status, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant dueAt) {}
    public record Item(Receipt receipt, String type, String purpose, Long department, Long applicationId, Long accessId,
                       Long candidateId, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant recheckAt,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) Instant availableUntil,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) Instant retainUntil,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) Instant restoreUntil,
                       Long expectedEvent, List<String> actions, List<PrivacyMapper.Handler> handlers,
                       List<PrivacyMapper.Event> history) {}
    public record Listing(List<Item> items, List<org.openats.modules.application.mapper.PrivacyDataMapper.Rule> rules,
                          List<org.openats.modules.application.mapper.PrivacyDataMapper.Due> due) {}

    static <T> ApiResponse<T> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    static <T> ApiResponse<T> conflict() { return ApiResponse.userErrorParam("状态或权限已变化，请刷新后重试"); }
    private static boolean copy(PrivacyEntity row) { return Set.of("ACCESS","COPY").contains(row.getRequestType()); }

    private String digest(Command input) {
        try { return PortalService.digest(json.writeValueAsString(input)); }
        catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalArgumentException("请求无效"); }
    }

    @Transactional(readOnly=true)
    public ApiResponse<List<Long>> targets(Search input) {
        var actor = access.scope(input.getCompanyId(),staff.currentStaffId());
        if (actor.grant(new Target(null,input.getDepartmentId(),false,null,null),"REGISTER",null)==null) return denied();
        return ApiResponse.ok(mapper.targets(input.getCompanyId(),input.getDepartmentId(),input.getTarget(),input.getId())
                .stream().filter(t -> !"ERASED".equals(t.state()) && actor.grant(t,"REGISTER",null)!=null)
                .limit(50).map(Target::id).toList());
    }

    private List<PrivacyMapper.Handler> handlers(PrivacyEntity row, Target target) {
        return mapper.handlers(row.getCompanyId()).stream().filter(h -> {
            var s = access.scope(row.getCompanyId(),h.employee());
            return s.menu().test("privacy:query") && s.grant(target,"REVIEW",h.assignment())!=null
                    && (!"VERIFY".equals(row.getStatus()) || s.grant(target,"REGISTER",h.assignment())!=null);
        }).toList();
    }

    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ApiResponse<Listing> query(Query input) {
        Long company = input.getCompanyId(), actor = staff.currentStaffId();
        var scope = access.scope(company,actor);
        if (scope.grants().stream().noneMatch(g -> g.actions().stream().anyMatch(a -> a.startsWith("PRIVACY_"))))
            return denied();
        var items = new ArrayList<Item>();
        for (var row : mapper.requests(company,input.getId())) {
            var target = access.target(row);
            if (target==null) continue;
            boolean registration = actor.equals(row.getRegisteredBy()) && scope.grant(target,"REGISTER",row.getRegisteredAssignmentId())!=null;
            boolean dispatch = scope.grant(target,"ASSIGN",null)!=null;
            boolean assigned = access.responsible(scope,target,row,required(row));
            if (!registration && !dispatch && !assigned) continue;
            boolean stale = access.stale(target,row);
            boolean verify = "VERIFY".equals(row.getStatus());
            var actions = new ArrayList<String>();
            if (!closed(row)) {
                if (verify && verifier(scope,target,row)) actions.add("VERIFY");
                if (dispatch) actions.add("ASSIGN");
                if (!verify && assigned && !stale) actions.add(required(row));
            }
            boolean detail = assigned && !stale;
            items.add(new Item(new Receipt(row.getRequestId(),row.getVersion(),stale ? "UNASSIGNED" : row.getStatus(),row.getDueAt()),
                    detail || registration ? row.getRequestType() : null, detail || registration ? row.getPurpose() : null,
                    row.getDepartmentId(),detail ? row.getApplicationId() : null, detail ? row.getAccessId() : null,
                    detail ? row.getCandidateId() : null,row.getRecheckAt(),detail ? row.getAvailableUntil() : null,
                    detail ? row.getRetainUntil() : null,detail ? row.getRestoreUntil() : null,
                    detail ? data.latest(row) : null,actions,actions.contains("ASSIGN") ? handlers(row,target) : List.of(),
                    detail ? mapper.history(company,row.getRequestId()) : List.of()));
        }
        return ApiResponse.ok(new Listing(items,data.rules(company,scope),access.due(company,scope,Instant.now())));
    }

    private static boolean setTarget(PrivacyEntity row, org.openats.modules.application.dto.PrivacyDTO.Target input) {
        long n = java.util.stream.Stream.of(input.getApplicationId(),input.getAccessId(),input.getCandidateId())
                .filter(Objects::nonNull).count();
        if (n>1 || (n==1)!=(input.getBasis()!=null)
                || n==1 && (!"APPLICATION".equals(row.getPurpose()) || "CORRECT".equals(row.getRequestType()))
                    && input.getApplicationId()==null) return false;
        if (row.getApplicationId()!=null && !row.getApplicationId().equals(input.getApplicationId())
                || row.getCandidateId()!=null && !row.getCandidateId().equals(input.getCandidateId())
                || row.getAccessId()!=null && !row.getAccessId().equals(input.getAccessId())) return false;
        row.setApplicationId(input.getApplicationId());
        row.setAccessId(input.getAccessId());
        row.setCandidateId(input.getCandidateId());
        row.setChannel(input.getChannel());
        row.setVerificationRef(input.getBasis());
        row.setVerifiedAt(n==1 ? Instant.now() : null);
        row.setStatus(n==1 ? "UNASSIGNED" : "VERIFY");
        return true;
    }

    private boolean lock(PrivacyEntity row, Long actor, Long other) {
        mapper.lockAccess(row);
        if (!recruiting.lockForWrite(row.getCompanyId(),List.of(row.getDepartmentId()),
                other==null ? List.of(actor) : List.of(actor,other))) return false;
        if (row.getApplicationId()!=null && mapper.lockApplication(row.getCompanyId(),row.getApplicationId())==null) return false;
        return row.getCandidateId()==null || mapper.lockCandidate(row.getCompanyId(),row.getCandidateId())!=null;
    }

    public ApiResponse<?> register(Registration input) {
        var row = new PrivacyEntity();
        Long actor = staff.currentStaffId();
        row.setCompanyId(input.getCompanyId());
        row.setDepartmentId(input.getDepartmentId());
        row.setRequestType(input.getType());
        row.setPurpose(input.getPurpose());
        row.setDueAt(input.getDueAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        row.setVersion(1L);
        boolean purposeChange = Set.of("WITHDRAW","CONSENT").contains(input.getType());
        boolean purposeScoped = !"APPLICATION".equals(input.getPurpose());
        if (purposeChange && !purposeScoped || purposeScoped && (!PortalService.PURPOSE_NOTICES.containsKey(input.getPurpose())
                || !Set.of("WITHDRAW","CONSENT","RESTRICT","RESTORE","ERASE").contains(input.getType()))) return denied();
        if (!setTarget(row,input) || !lock(row,actor,null)) return denied();
        var target = access.target(row);
        var grant = access.scope(row.getCompanyId(),actor).grant(target,"REGISTER",null);
        if (grant==null || "ERASED".equals(target.state())) return denied();
        var prior = replay(input,"REGISTER",actor);
        if (prior!=null) return prior;
        if (!input.getDueAt().isAfter(Instant.now())) return conflict();
        row.setRegisteredBy(actor);
        row.setRegisteredAssignmentId(grant.id());
        if (mapper.create(row)!=1) throw new IllegalStateException("登记失败");
        return remember(input,row,grant,"REGISTER",null);
    }

    private ApiResponse<?> replay(Command input, String op, Long actor) {
        var prior = mapper.prior(input.getCompanyId(),actor,op,input.getCommandId());
        if (prior==null) return null;
        if (!prior.digest().equals(digest(input)) || "DOWNLOAD".equals(op)) return conflict();
        var row = mapper.find(input.getCompanyId(),prior.id(),false);
        return ApiResponse.ok(new Receipt(prior.id(),prior.version(),prior.status(),row.getDueAt()));
    }

    private ApiResponse<?> remember(Command input, PrivacyEntity row, Grant grant, String op, Object result) {
        mapper.event(row,staff.currentStaffId(),grant.id(),op,row.getStatus(),"REQUEST",row.getRequestId().toString(),
                input.getBasis(),input.getCommandId(),digest(input));
        return ApiResponse.ok(result!=null ? result : new Receipt(row.getRequestId(),row.getVersion(),row.getStatus(),row.getDueAt()));
    }

    public ApiResponse<?> change(Command input, String op) {
        Long actor = staff.currentStaffId(), company = input.getCompanyId();
        if (input.getId()==null || input.getBasis()==null) return denied();
        var row = mapper.find(company,input.getId(),false);
        if (row==null) return denied();
        Long other = null;
        if (input instanceof Assignment a) {
            other = mapper.handlers(company).stream().filter(h -> h.assignment().equals(a.getAssignmentId()))
                    .map(PrivacyMapper.Handler::employee).findFirst().orElse(null);
            if (other==null) return denied();
        }
        if (input instanceof Verification v && !v.isRejected() && !setTarget(row,v)) return denied();
        if (!lock(row,actor,other)) return denied();
        row = mapper.find(company,input.getId(),true);
        if (row==null) return denied();
        var target = access.target(row);
        var scope = access.scope(company,actor);
        boolean verify = input instanceof Verification, assign = input instanceof Assignment;
        var grant = scope.grant(target,verify ? "REGISTER" : op,
                verify ? verifierAssignment(row) : assign ? null : row.getHandlerAssignmentId());
        if (grant==null || !scope.menu().test("privacy:query") || verify && !verifier(scope,target,row)
                || !verify && !assign && !actor.equals(row.getHandlerId())) return denied();
        var prior = replay(input,op,actor);
        if (prior!=null) return prior;
        Long version = verify ? ((Verification)input).getVersion() : ((Change)input).getVersion();
        if (!row.getVersion().equals(version) || closed(row)) return conflict();
        String before = row.getStatus();
        Object result = null;
        if (input instanceof Verification v) {
            if (!"VERIFY".equals(before)) return conflict();
            if (v.isRejected()) row.setStatus("DENIED");
            else if (!setTarget(row,v) || scope.grant(access.target(row),"REGISTER",grant.id())==null) return denied();
            row.setHandlerId(null);
            row.setHandlerAssignmentId(null);
        } else if (input instanceof Assignment a) {
            if (handlers(row,target).stream().noneMatch(h -> h.assignment().equals(a.getAssignmentId())))
                return denied();
            row.setHandlerId(other);
            row.setHandlerAssignmentId(a.getAssignmentId());
            row.setStatus("VERIFY".equals(before) ? "VERIFY" : "REVIEW");
            row.setCopyDigest(null);
            row.setAvailableUntil(null);
            row.setRecipientRef(null);
        } else if (input instanceof Decision d) {
            if (!Set.of("REVIEW","RECHECK").contains(before)) return conflict();
            switch (d.getDecision()) {
                case "SUPPLEMENT" -> {
                    row.setStatus("VERIFY");
                    row.setHandlerId(null);
                    row.setHandlerAssignmentId(null);
                }
                case "REJECT" -> row.setStatus("DENIED");
                case "DEFER" -> {
                    if (d.getRecheckAt()==null) return conflict();
                    row.setStatus("RECHECK");
                    row.setRecheckAt(d.getRecheckAt());
                }
                case "APPROVE" -> {
                    if (copy(row) && (d.getRecipient()==null || d.getAvailableUntil()==null)) return conflict();
                    row.setRecipientRef(d.getRecipient());
                    row.setAvailableUntil(d.getAvailableUntil());
                    row.setStatus("EXECUTING");
                }
                default -> { return denied(); }
            }
        } else if (input instanceof Execution e) {
            if (!"EXECUTING".equals(before)) return conflict();
            if (!data.execute(row,target,e,grant,actor,digest(input))) {
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return conflict();
            }
        } else if (input instanceof Download d) {
            if (!"READY".equals(before) || !copy(row) || !d.getRecipient().equals(row.getRecipientRef())
                    || !grant.fields().contains("CONTACT") || !grant.actions().contains("PRIVACY_EXECUTE") || !staff.has("privacy:execute")) return denied();
            result = data.download(row,target);
            if (result==null) return denied();
            row.setStatus("DONE");
            row.setCopyDigest(null);
        } else return denied();
        if (!"RECHECK".equals(row.getStatus())) row.setRecheckAt(null);
        if (mapper.update(row)!=1) throw new IllegalStateException("隐私请求更新失败");
        row.setVersion(row.getVersion()+1);
        return remember(input,row,grant,op,result);
    }

    public ApiResponse<?> policy(Policy input) {
        return data.policy(input,digest(input));
    }
}
