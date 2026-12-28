package org.openats.modules.opening.api;

import java.util.List;
import java.util.Map;
import org.openats.modules.opening.api.ApplicationAccess.Scope;

public interface CaseOpenings {
    record Target(Long openingId, String title, Long version) {}
    record Pair(Long targetVersion, boolean selectable, boolean accepting, boolean sourceOpen) {}
    List<Target> targets(Scope scope, Long source, String keyword);
    Map<Long, Long> versions(Long company, List<Long> openings);
    Pair lock(Long company, Long source, Long target);
}
