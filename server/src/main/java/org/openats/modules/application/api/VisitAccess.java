package org.openats.modules.application.api;

import java.util.List;
import java.util.Map;

/** Call only for already-authorized resource rows. History retains its own flow even after re-entry. */
public interface VisitAccess {
    record Visit(Long visitId, Integer flowVersion, Long currentVersion, boolean schedule, boolean draft,
                 boolean issuedVisit, boolean withdrawalPending) {
        public boolean canRecordInterview() { return schedule && (current() || issuedVisit); }
        public boolean current() { return currentVersion != null; }
    }
    Map<Long, Visit> visits(Long company, List<Long> ids);
}
