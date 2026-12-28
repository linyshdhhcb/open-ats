package org.openats.modules.opening.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.model.CurrentStaff;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.openats.modules.opening.api.CaseOpenings;
import org.openats.modules.opening.api.FlowCatalog;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.OpeningVO;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CaseOpeningService implements CaseOpenings {
    private final OpeningAccess access;
    private final CurrentStaff identity;
    private final OpeningMapper mapper;
    private final FlowCatalog flows;

    private static boolean destination(OpeningVO row, Grant from, Grant receiver, Long actor) {
        return from != null && from.permits(row.getDepartmentId(), "APPLICATION_CASE_CREATE")
                && receiver != null && !receiver.manager() && receiver.permits(row.getDepartmentId(), "OPENING_READ")
                && receiver.actions().containsAll(List.of("APPLICATION_READ", "APPLICATION_CASE_READ", "APPLICATION_CASE_DECISION"))
                && (!row.isConfidential() || actor.equals(row.getOwnerEmployeeId())
                    && receiver.actions().contains("OPENING_CONFIDENTIAL_READ"));
    }

    @Override
    public List<Target> targets(Scope scope, Long source, String keyword) {
        var from = access.grants(scope.companyId(), scope.actorId()).stream()
                .filter(g -> g.id().equals(scope.assignmentId())).findFirst().orElse(null);
        if (from == null) return List.of();
        var rows = mapper.destinations(scope.companyId(), source, keyword, from.department());
        var owners = access.activeAssignments(scope.companyId(),
                rows.stream().map(OpeningVO::getOwnerAssignmentId).distinct().toList());
        var published = flows.revisions(scope.companyId(), rows.stream().map(OpeningVO::getFlowRevisionId).distinct().toList());
        return rows.stream().filter(r -> published.containsKey(r.getFlowRevisionId()) && published.get(r.getFlowRevisionId()).published())
                .filter(r -> destination(r, from, owners.get(r.getOwnerAssignmentId()), scope.actorId()))
                .map(r -> new Target(r.getOpeningId(), r.getTitle(), r.getVersion())).toList();
    }

    @Override
    public Map<Long, Long> versions(Long company, List<Long> openings) {
        if (openings.isEmpty()) return Map.of();
        return mapper.selected(company, openings, false).stream()
                .collect(Collectors.toMap(OpeningVO::getOpeningId, OpeningVO::getVersion));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Pair lock(Long company, Long source, Long target) {
        var actor = identity.currentStaffId();
        if (source == null || source.equals(target) || actor == null) return null;
        var ids = List.of(source, target);
        var before = mapper.selected(company, ids, false);
        if (before.size() != 2 || !access.lockForWrite(company, before.stream().map(OpeningVO::getDepartmentId).toList(),
                List.of(actor))) return null;
        var locked = mapper.selected(company, ids, true);
        if (locked.size() != 2) return null;
        var a = locked.get(0).getOpeningId().equals(source) ? locked.get(0) : locked.get(1);
        var b = locked.get(0) == a ? locked.get(1) : locked.get(0);
        var owners = access.activeAssignments(company, locked.stream().map(OpeningVO::getOwnerAssignmentId).distinct().toList());
        var flow = flows.revision(company, b.getFlowRevisionId());
        boolean eligible = actor.equals(a.getOwnerEmployeeId()) && destination(b, owners.get(a.getOwnerAssignmentId()),
                owners.get(b.getOwnerAssignmentId()), actor);
        return new Pair(b.getVersion(), eligible, "ACCEPTING".equals(b.getIntakeStatus()) && flow != null && flow.published(),
                !"CLOSED".equals(a.getIntakeStatus()));
    }
}
