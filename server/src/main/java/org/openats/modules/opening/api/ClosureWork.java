package org.openats.modules.opening.api;

import java.util.List;

/** Each domain owns the facts behind its handoff. No free-form object lookup is exposed. */
public interface ClosureWork {
    record Fact(String type, Long id, Long version, String state, Long assignment, String action,
                boolean finished, Long caseId, String detail) {}
    String domain();
    List<Fact> inspectOpening(Long company, Long opening, Long owner);
}
