package org.openats.modules.opening.api;

import java.util.List;

/** Company-scoped offer facts for the seats already authorized by the opening module. */
public interface SeatFacts {
    record Fact(Long seatId, Long applicationId, Long offerId, Long occupationId, String groupCode, Long arrivalId) {}
    List<Fact> commitments(Long company, List<Long> seats);
}
