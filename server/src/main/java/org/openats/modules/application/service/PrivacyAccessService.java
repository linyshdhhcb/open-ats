package org.openats.modules.application.service;

import java.time.Instant;
import java.util.*;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.openats.common.model.CurrentStaff;
import org.openats.modules.application.api.PrivacyQueue;
import org.openats.modules.application.entity.PrivacyEntity;
import org.openats.modules.application.mapper.PrivacyMapper;
import org.openats.modules.application.mapper.PrivacyMapper.Target;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PrivacyAccessService implements PrivacyQueue {
    private final CurrentStaff staff;
    private final EmployeeDirectory directory;
    private final EmployeeAccess menus;
    private final OpeningAccess access;
    private final PrivacyMapper mapper;
    private final org.openats.modules.application.mapper.PrivacyDataMapper data;

    List<org.openats.modules.application.mapper.PrivacyDataMapper.Due> due(Long company, Scope scope, Instant now) {
        if (!scope.menu().test("privacy:assign") || scope.grants().stream().noneMatch(g ->
                g.manager() && g.actions().contains("PRIVACY_ASSIGN"))) return List.of();
        return data.due(company,now).stream().filter(d ->
                scope.grant(new Target(d.application(),d.department(),d.confidential(),"ACTIVE",null),"ASSIGN",null)!=null).toList();
    }

    record Scope(Long actor, List<Grant> grants, Predicate<String> menu) {
        Grant grant(Target target, String action, Long assignment) {
            if (target==null || !menu.test("privacy:"+action.toLowerCase(Locale.ROOT))) return null;
            return grants.stream().filter(g -> (assignment==null || assignment.equals(g.id()))
                    && ("REGISTER".equals(action) || g.manager())
                    && g.permits(target.department(),"PRIVACY_"+action)
                    && (!target.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")))
                    .findFirst().orElse(null);
        }
    }

    Scope scope(Long company, Long actor) {
        if (actor==null) return new Scope(null,List.of(),s -> false);
        return new Scope(actor,access.grants(company,actor),actor.equals(staff.currentStaffId())
                ? staff::has : menus.permitted(directory.findById(actor)));
    }

    Target target(PrivacyEntity row) {
        String type;
        Long id;
        if (row.getApplicationId()!=null) { type="APPLICATION"; id=row.getApplicationId(); }
        else if (row.getAccessId()!=null) { type="DRAFT"; id=row.getAccessId(); }
        else if (row.getCandidateId()!=null) { type="PROFILE"; id=row.getCandidateId(); }
        else return new Target(null,row.getDepartmentId(),false,"VERIFY",null);
        return mapper.targets(row.getCompanyId(),row.getDepartmentId(),type,id).stream().findFirst().orElse(null);
    }

    static boolean closed(PrivacyEntity row) {
        return Set.of("DONE","DENIED").contains(row.getStatus());
    }

    static String required(PrivacyEntity row) {
        return switch (row.getStatus()) {
            case "VERIFY" -> "REGISTER";
            case "EXECUTING" -> "EXECUTE";
            case "READY" -> "DOWNLOAD";
            default -> "REVIEW";
        };
    }

    static Long verifierAssignment(PrivacyEntity row) {
        return row.getHandlerId()==null ? row.getRegisteredAssignmentId() : row.getHandlerAssignmentId();
    }

    static boolean verifier(Scope scope, Target target, PrivacyEntity row) {
        return scope.actor().equals(row.getHandlerId()==null ? row.getRegisteredBy() : row.getHandlerId())
                && scope.grant(target,"REGISTER",verifierAssignment(row))!=null;
    }

    boolean responsible(Scope actor, Target target, PrivacyEntity row, String operation) {
        return actor.actor().equals(row.getHandlerId())
                && actor.grant(target,operation,row.getHandlerAssignmentId())!=null;
    }

    boolean stale(Target target, PrivacyEntity row) {
        if (closed(row)) return false;
        if ("VERIFY".equals(row.getStatus())) {
            var assigned = scope(row.getCompanyId(),row.getHandlerId()==null ? row.getRegisteredBy() : row.getHandlerId());
            return !assigned.menu().test("privacy:query") || !verifier(assigned,target,row);
        }
        if (row.getHandlerId()==null) return false;
        var owner = scope(row.getCompanyId(),row.getHandlerId());
        return !owner.menu().test("privacy:query") || !responsible(owner,target,row,required(row));
    }

    @Override
    public List<Task> current(Long company, Long actor, boolean team) {
        var scope = scope(company,actor);
        if (!scope.menu().test("privacy:query") || scope.grants().stream().noneMatch(g ->
                g.actions().stream().anyMatch(a -> a.startsWith("PRIVACY_")))) return List.of();
        var tasks = new ArrayList<Task>();
        for (var d : due(company,scope,Instant.now())) {
            tasks.add(new Task(d.application(),d.rule(),actor,d.expires(),false,true));
        }
        for (var row : mapper.requests(company,null)) {
            var target = target(row);
            if (target==null) continue;
            boolean dispatch = scope.grant(target,"ASSIGN",null)!=null;
            boolean verify = "VERIFY".equals(row.getStatus());
            boolean available = !verify && (row.getHandlerId()==null || stale(target,row));
            if (team ? !dispatch : verify
                    ? !(verifier(scope,target,row) || dispatch && stale(target,row))
                    : available ? !dispatch : !responsible(scope,target,row,required(row))) continue;
            Instant due = row.getRecheckAt()==null ? row.getDueAt() : row.getRecheckAt();
            tasks.add(new Task(row.getRequestId(),row.getVersion(),
                    team && row.getHandlerId()!=null && !available ? row.getHandlerId() : actor,due,closed(row),false));
        }
        return tasks;
    }
}
