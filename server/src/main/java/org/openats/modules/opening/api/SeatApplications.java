package org.openats.modules.opening.api;

import java.util.List;
import java.util.Map;

/** Only stage and unresolved intent, never candidate data. */
public interface SeatApplications {
    record Status(Long openingId, String stage, boolean withdrawalPending) {}
    Map<Long, Status> statuses(Long company, List<Long> applications);
}
