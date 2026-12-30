package org.openats.modules.offer.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.opening.api.OpeningDuty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OfferOpeningDutyService implements OpeningDuty, org.openats.modules.opening.api.ClosureWork, org.openats.modules.opening.api.SeatFacts, org.openats.modules.application.api.PauseWork,
        org.openats.modules.application.api.CorrectionWork {
    @Override
    public List<Impact> impacts(Long company, Long application) {
        return mapper.impacts(company, application).stream()
                .map(r -> new Impact(r.type(), r.id(), r.version(), r.status())).toList();
    }

    private final OfferMapper mapper;

    @Override
    public String domain() { return "OFFER"; }

    @Override
    public List<org.openats.modules.opening.api.ClosureWork.Fact> inspectOpening(Long company, Long opening, Long owner) {
        return mapper.closure(company, opening, owner).stream()
                .map(r -> new org.openats.modules.opening.api.ClosureWork.Fact(r.type(), r.id(), r.version(), r.state(),
                        r.assignment(), r.action(), r.finished(), r.caseId(), r.detail())).toList();
    }

    private final org.openats.modules.recruiting.api.OpeningAccess access;

    @Override
    public List<org.openats.modules.opening.api.SeatFacts.Fact> commitments(Long company, List<Long> seats) {
        if (seats.isEmpty()) return List.of();
        return mapper.commitments(company, seats).stream()
                .map(r -> new org.openats.modules.opening.api.SeatFacts.Fact(r.seatId(), r.applicationId(), r.offerId(), r.occupationId(), r.groupCode(), r.arrivalId())).toList();
    }

    @Override
    public String type() { return "DRAFT"; }

    @Override
    public List<Disposition> inspect(Long company, Long visit, Long version, Long assignment) {
        return mapper.inspect(company, visit, version).stream()
                .map(i -> new Disposition("DRAFT", i.id(), i.version(), "INVALIDATE", i.assignmentId())).toList();
    }

    @Override
    public List<String> blockers(Change change) {
        if (change.confidential()) {
            for (var release : mapper.pendingReleases(change)) {
                boolean eligible = access.grants(change.companyId(), release.employeeId()).stream()
                        .anyMatch(g -> g.id().equals(release.assignmentId())
                                && g.permits(release.departmentId(), "OFFER_RELEASE")
                                && g.actions().containsAll(List.of("OFFER_READ", "OPENING_CONFIDENTIAL_READ")));
                if (!eligible) return List.of("存在无保密办理权的待释放经办人，请先改派或完成释放");
            }
        }
        var pending = mapper.pendingDuties(change);
        if (pending.isEmpty()) return List.of();
        for (var status : pending) {
            String action = switch (status) {
                case "RELEASE" -> "OFFER_RELEASE";
                case "DRAFT" -> "OFFER_ISSUE";
                case "ISSUED" -> "OFFER_RESPOND";
                case "ACCEPTED" -> "OFFER_ARRIVAL";
                default -> throw new IllegalStateException("未知录用状态");
            };
            if (change.manager() || !change.actions().containsAll(List.of("OFFER_READ", action)))
                return List.of("在途录用缺少具备对应办理权限的负责人，请先完成交接");
        }
        return List.of();
    }
}
