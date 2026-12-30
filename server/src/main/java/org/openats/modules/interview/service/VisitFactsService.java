package org.openats.modules.interview.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.openats.modules.application.api.VisitFacts;
import org.openats.modules.interview.mapper.InterviewMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VisitFactsService implements VisitFacts {
    private final InterviewMapper mapper;

    @Override
    public Interviews interviews(Long company, List<Long> visits) {
        var scheduled = new HashSet<Long>();
        var completed = new HashSet<Long>();
        var pending = new HashSet<Long>();
        var blocked = new HashSet<Long>();
        var missing = new HashMap<Long,List<MissingReview>>();
        if (!visits.isEmpty()) {
            for (var fact : mapper.facts(company, visits)) {
                scheduled.add(fact.visitId());
                if ("PRESENT".equals(fact.attendance()) && fact.evaluated()) completed.add(fact.visitId());
                else if (!"ABSENT".equals(fact.attendance()) && !fact.waived()) {
                    pending.add(fact.visitId());
                    if (fact.submittedInRound() == 0 || !"PRESENT".equals(fact.attendance())) {
                        blocked.add(fact.visitId());
                    } else {
                        missing.computeIfAbsent(fact.visitId(), id -> new ArrayList<>()).add(
                                new MissingReview(fact.roundNo(), fact.participationId(), fact.version(), fact.reviewerName()));
                    }
                }
            }
        }
        completed.removeAll(pending);
        missing.keySet().removeAll(blocked);
        return new Interviews(Set.copyOf(scheduled), Set.copyOf(completed), Set.copyOf(pending), Map.copyOf(missing));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void recordWaivers(Long company, Long actor, String requestId, Long visit, List<ReviewWaiver> waivers) {
        if (mapper.recordWaivers(company, actor, requestId, visit, waivers) != waivers.size())
            throw new IllegalStateException("面试参与人或评价已变化");
    }
}
