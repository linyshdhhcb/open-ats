package org.openats.modules.interview.service;

import java.util.HashSet;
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
        if (!visits.isEmpty()) {
            for (var fact : mapper.facts(company, visits)) {
                scheduled.add(fact.visitId());
                if ("PRESENT".equals(fact.attendance()) && fact.evaluated()) completed.add(fact.visitId());
                else if (!"ABSENT".equals(fact.attendance())) pending.add(fact.visitId());
            }
        }
        return new Interviews(Set.copyOf(scheduled), Set.copyOf(completed), Set.copyOf(pending));
    }
}
