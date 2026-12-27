package org.openats.modules.opening.api;

import java.util.List;

public interface OfferTerms {
    record Terms(Long companyId, Long openingId, Long departmentId, Long assignmentId, Long ownerId,
                 Long seatId, Integer seatNo, String title, String location, String seatLocation, String status) {}
    List<Terms> terms(List<Long> seats, boolean lock);
}
