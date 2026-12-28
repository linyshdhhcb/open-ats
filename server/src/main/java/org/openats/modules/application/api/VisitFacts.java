package org.openats.modules.application.api;

import java.util.List;
import java.util.Set;

public interface VisitFacts {
    record Interviews(Set<Long> scheduled, Set<Long> completed, Set<Long> pending) {}
    Interviews interviews(Long company, List<Long> visits);
}
