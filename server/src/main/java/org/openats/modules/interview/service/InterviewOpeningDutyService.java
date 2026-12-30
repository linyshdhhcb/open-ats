package org.openats.modules.interview.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.modules.interview.mapper.InterviewMapper;
import org.openats.modules.opening.api.OpeningDuty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InterviewOpeningDutyService implements OpeningDuty, org.openats.modules.opening.api.ClosureWork, org.openats.modules.application.api.PauseWork,
        org.openats.modules.application.api.CorrectionWork {
    @Override
    public List<Impact> impacts(Long company, Long application) {
        return mapper.impacts(company, application).stream()
                .map(r -> new Impact(r.type(), r.id(), r.version(), r.status())).toList();
    }

    private final InterviewMapper mapper;
    private final org.openats.modules.organization.api.EmployeeDirectory directory;
    private final org.openats.modules.permission.api.EmployeeAccess accessRights;

    private boolean canRecord(Long employee) {
        var allowed = accessRights.permitted(directory.findById(employee));
        return allowed.test("interview:query") && allowed.test("interview:result");
    }

    @Override
    public String domain() { return "INTERVIEW"; }

    @Override
    public List<org.openats.modules.opening.api.ClosureWork.Fact> inspectOpening(Long company, Long opening, Long owner) {
        return mapper.closure(company, opening, owner).stream()
                .map(r -> new org.openats.modules.opening.api.ClosureWork.Fact(r.type(), r.id(), r.version(), r.state(),
                        r.assignment(), r.action(), r.finished(), r.caseId(), r.detail())).toList();
    }

    private final org.openats.modules.recruiting.api.OpeningAccess access;

    @Override
    public String type() { return "INTERVIEW"; }

    @Override
    public List<Disposition> inspect(Long company, Long visit, Long version, Long assignment) {
        var pending = mapper.inspect(company, visit, version);
        if (pending.isEmpty()) return List.of();
        var valid = access.activeAssignments(company, pending.stream().map(InterviewMapper.PauseItem::assignmentId).distinct().toList());
        return pending.stream().map(i -> {
            var handler = valid.get(i.assignmentId());
            boolean visible = assignment.equals(i.scheduler()) && handler != null && handler.permits(i.department(), "INTERVIEW_RESULT");
            return new Disposition("INTERVIEW", i.id(), i.version(), "KEEP", visible ? i.assignmentId() : null);
        }).toList();
    }

    @Override
    public List<String> blockers(Change change) {
        var pending = mapper.pendingDuties(change);
        if (pending.isEmpty()) return List.of();
        if (!change.manager() && change.actions().containsAll(InterviewService.SCHEDULER)
                && change.actions().contains("INTERVIEW_ATTENDANCE")
                && canRecord(mapper.successorEmployee(change))) return List.of();
        var assignments = access.activeAssignments(change.companyId(), pending.stream()
                .map(InterviewMapper.PendingInterview::interviewerAssignmentId).distinct().toList());
        var withoutRecorder = new java.util.HashSet<Long>();
        pending.forEach(task -> withoutRecorder.add(task.interviewId()));
        for (var task : pending) {
            var grant = assignments.get(task.interviewerAssignmentId());
            if (grant != null && grant.permits(task.departmentId(), "INTERVIEW_ATTENDANCE")
                    && canRecord(task.interviewerEmployeeId()))
                withoutRecorder.remove(task.interviewId());
        }
        if (!withoutRecorder.isEmpty()) return List.of("面试出席尚未登记且面试官没有登记权限，请先完成登记或授权");
        return List.of();
    }
}
