package org.openats.modules.opening.api;

import java.util.List;

/** Downstream domains evaluate their unfinished responsibilities within the caller's company transaction. */
public interface OpeningDuty {
    record Change(Long companyId, Long openingId, Long ownerAssignmentId, boolean manager,
                  List<String> actions, boolean confidential) {}
    List<String> blockers(Change change);
    default void handoff(Change change) {}
    default List<Long> pausedOpenings(Long company, List<Long> openings) { return List.of(); }
}
