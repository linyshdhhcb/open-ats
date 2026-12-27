package org.openats.modules.opening.api;

import java.util.List;

public interface OfferTerms {
    record Terms(Long companyId, Long openingId, Long departmentId, Long assignmentId, Long ownerId,
                 Long seatId, Integer seatNo, String title, String location, String seatLocation, String status) {}
    List<Terms> terms(List<Long> seats, boolean lock);

    record Reservation(Long occupationId, java.time.Instant occupiedAt) {}
    Reservation occupy(Terms seat, Long offerId, Long contentVersion);
    record Claim(Long company, Long seat, Long offer, Long content, Long occupation, java.time.Instant at) {}
    boolean active(Claim claim);
    void settle(Claim claim, boolean fill);
}
