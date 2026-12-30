package org.openats.modules.application.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.FlowMigrationDTO;
import org.openats.modules.application.entity.FlowEntity;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.application.mapper.FlowMigrationMapper;
import org.openats.modules.application.mapper.FlowMigrationMapper.*;
import org.openats.modules.application.vo.FlowMigrationVO.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FlowMigrationService {
    private final CurrentStaff actor;
    private final ApplicationAccess openings;
    private final ApplicationService applications;
    private final FlowMapper flows;
    private final FlowMigrationMapper mapper;

    private Scope scope(Long opening, boolean revert, boolean lock) {
        if (!actor.has("application:board") || !actor.has("application:advance")
                || !actor.has(revert ? "application:migrateRevert" : "application:migrate")
                || lock && !revert && !actor.has("application:migrateExecute")) return null;
        var operation = !lock ? Operation.BOARD : (revert ? Operation.REVERT_FLOW : Operation.MIGRATE);
        var scope = openings.applicationScope(opening,operation);
        return scope != null && !scope.restricted() && scope.advance() && scope.flowRevisionId() != null
                && scope.actions().contains(revert ? "APPLICATION_MIGRATE_REVERT" : "APPLICATION_MIGRATE")
                ? scope : null;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<Preview> preview(FlowMigrationDTO.Preview input, boolean revert) {
        var scope = scope(input.openingId(),revert,false);
        if (scope == null) return denied();
        var ids = input.ids() == null ? List.<Long>of() : input.ids();
        var facts = mapper.facts(scope,input.openingId(),ids,Objects.requireNonNullElse(input.after(),0L),revert);
        if (!ids.isEmpty() && facts.size() != ids.size()) return denied();
        return ApiResponse.ok(plan(scope,input.openingId(),facts,revert,!ids.isEmpty()));
    }

    private Preview plan(Scope scope, Long opening, List<Fact> facts, boolean revert, boolean selected) {
        var bound = flows.detail(scope.companyId(),scope.flowRevisionId());
        var revisions = new HashMap<Integer,FlowEntity>();
        var graphs = new HashMap<Integer,FlowEquivalence>();
        var labels = new TreeMap<Integer,Map<String,String>>();
        var rows = new ArrayList<Row>();
        var checks = new ArrayList<String>();
        for (var f : facts.subList(0,Math.min(50,facts.size()))) {
            var source = revisions.computeIfAbsent(f.flowVersion(),n -> flows.byVersion(scope.companyId(),n));
            var target = revert ? f.previousFlow() == null ? null :
                    revisions.computeIfAbsent(f.previousFlow(),n -> flows.byVersion(scope.companyId(),n)) : bound;
            String blocker = f.blocker();
            String mapping = null;
            if (blocker == null && revert && (f.itemId() == null || !f.visitId().equals(f.migratedVisit())
                    || !f.version().equals(f.migratedVersion()) || !f.stateDigest().equals(f.migratedDigest())))
                blocker = "CHANGED";
            if (blocker == null && (source == null || target == null || !"PUBLISHED".equals(target.getStatus())
                    || !applications.enabled(target.getFlowVersion()))) blocker = "UNAVAILABLE";
            if (blocker == null && source.getFlowVersion().equals(target.getFlowVersion())) blocker = "CURRENT";
            if (blocker == null) {
                var from = graphs.computeIfAbsent(source.getFlowVersion(),v -> new FlowEquivalence(source));
                var to = graphs.computeIfAbsent(target.getFlowVersion(),v -> new FlowEquivalence(target));
                mapping = from.equivalent(f.stage(),to);
                if (mapping == null || revert && !mapping.equals(f.previousStage())) blocker = "GATE";
            }
            // Display names are version-specific and must never become part of the replay key.
            projectLabel(labels,graphs,source,f.stage());
            projectLabel(labels,graphs,target,mapping);
            rows.add(new Row(f.applicationId(),f.version(),f.visitId(),f.flowVersion(),f.stage(),
                    target == null ? null : target.getFlowVersion(),mapping,revert ? f.itemId() : null,blocker));
            checks.add(ApplicationService.digest(f.openingVersion(),f.stateDigest(),
                    source == null ? null : source.getVersion(),target == null ? null : target.getVersion()));
        }
        int eligible = (int)rows.stream().filter(r -> r.blocker() == null).count();
        boolean allowed = selected && !rows.isEmpty() && eligible == rows.size();
        String digest = allowed ? ApplicationService.digest(scope.companyId(),opening,scope.assignmentId(),
                scope.actorId(),scope.flowRevisionId(),revert,rows,checks) : null;
        return new Preview(rows,eligible,allowed,facts.size()>50 ? rows.get(49).applicationId() : null,digest,labels);
    }

    private static void projectLabel(Map<Integer,Map<String,String>> labels, Map<Integer,FlowEquivalence> graphs,
                                     FlowEntity revision, String stage) {
        if (revision == null || stage == null) return;
        Integer version = revision.getFlowVersion();
        String label = graphs.computeIfAbsent(version, ignored -> new FlowEquivalence(revision)).label(stage);
        if (label != null) labels.computeIfAbsent(version, ignored -> new TreeMap<>()).put(stage,label);
    }

    @Transactional
    public ApiResponse<List<Receipt>> execute(FlowMigrationDTO.Command input, boolean revert) {
        Long opening = input.openingId();
        Scope scope = scope(opening,revert,true);
        if (scope == null) return denied();
        var mappings = input.mappings().stream().sorted(Comparator.comparing(FlowMigrationDTO.Mapping::applicationId)).toList();
        List<Long> ids = mappings.stream().map(FlowMigrationDTO.Mapping::applicationId).toList();
        if (!ids.equals(mapper.lockApplications(scope,opening,ids))) return denied();
        mapper.lockVisits(scope,ids);
        String digest = ApplicationService.digest(opening,mappings,input.previewDigest(),input.reason().strip());
        var key = new Key(scope.companyId(),scope.actorId(),scope.assignmentId(),opening,revert ? "REVERT" : "MIGRATE",
                input.requestId(),input.previewDigest(),digest,input.reason().strip());
        var prior = mapper.prior(key);
        if (prior != null) {
            if (!opening.equals(prior.openingId()) || !scope.assignmentId().equals(prior.assignmentId())) return denied();
            if (!digest.equals(prior.requestDigest())) return conflict();
            return ApiResponse.ok(mapper.receipts(scope.companyId(),prior.batchId()));
        }
        var facts = mapper.facts(scope,opening,ids,0L,revert);
        if (facts.size()!=ids.size()) return denied();
        var plan = plan(scope,opening,facts,revert,true);
        if (!plan.allowed() || !input.previewDigest().equals(plan.digest())) return conflict();
        var expected = plan.rows().stream().map(r -> new FlowMigrationDTO.Mapping(r.applicationId(),r.version(),
                r.visitId(),r.sourceFlow(),r.sourceStage(),r.targetFlow(),r.targetStage(),r.compensates())).toList();
        if (!mappings.equals(expected)) return conflict();

        var at = mapper.timestamp();
        String batch = UUID.randomUUID().toString();
        for (int i=0; i<facts.size(); i++) {
            Row row = plan.rows().get(i);
            if (mapper.leave(key,row,at)!=1 || mapper.change(key,row)!=1) throw inconsistent();
            Long visit = mapper.enter(key,row,at);
            if (visit == null) throw inconsistent();
            if (mapper.deadlines(key,row,visit)!=facts.get(i).deadlineCount()) throw inconsistent();
            if (mapper.remember(key,row,visit,batch,at,facts.get(i))!=1) throw inconsistent();
        }
        var receipts = mapper.receipts(scope.companyId(),batch);
        if (receipts.size()!=ids.size()) throw inconsistent();
        return ApiResponse.ok(receipts);
    }

    private static IllegalStateException inconsistent() {
        return new IllegalStateException("在途迁移未完成");
    }
    private static <T> ApiResponse<T> conflict() {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR,"办理条件已变化，请重新预览");
    }
    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }
}
