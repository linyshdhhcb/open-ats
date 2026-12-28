package org.openats.modules.application.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.opening.api.OpeningDuty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ApplicationOpeningDutyService implements OpeningDuty, org.openats.modules.opening.api.ClosureWork, org.openats.modules.opening.api.SeatApplications {
    private final ApplicationMapper mapper;

    @Override
    public String domain() { return "APPLICATION"; }

    @Override
    public List<org.openats.modules.opening.api.ClosureWork.Fact> inspectOpening(Long company, Long opening, Long owner) {
        return mapper.closure(company, opening, owner).stream()
                .map(r -> new org.openats.modules.opening.api.ClosureWork.Fact(r.type(), r.id(), r.version(), r.state(),
                        r.assignment(), r.action(), r.finished(), r.caseId(), r.detail())).toList();
    }


    @Override
    public java.util.Map<Long, Status> statuses(Long company, List<Long> applications) {
        if (applications.isEmpty()) return java.util.Map.of();
        return mapper.commitments(company, applications).stream().collect(java.util.stream.Collectors.toMap(
                org.openats.modules.application.entity.ApplicationEntity::getApplicationId,
                r -> new Status(r.getOpeningId(), r.getStage(), r.isWithdrawalPending())));
    }

    @Override
    public List<Long> pausedOpenings(Long company, List<Long> openings) {
        return mapper.pausedOpenings(company, openings);
    }

    @Override
    public void handoff(Change change) {
        mapper.handoffPauses(change);
    }

    @Override
    public List<String> blockers(Change change) {
        if (!change.actions().contains("APPLICATION_RESUME")
                && !pausedOpenings(change.companyId(), List.of(change.openingId())).isEmpty())
            return List.of("有暂停应聘待改派，请选择具备恢复权的跟进人");
        var pending = mapper.pendingDuties(change);
        if (pending.isEmpty()) return List.of();
        if (change.manager() || !change.actions().contains("APPLICATION_READ"))
            return List.of("在途应聘缺少可查看看板的负责人，请先完成交接");
        return List.of();
    }
}
