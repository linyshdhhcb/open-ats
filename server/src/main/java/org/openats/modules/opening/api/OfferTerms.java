package org.openats.modules.opening.api;

import java.util.List;

public interface OfferTerms {
    record Terms(Long companyId, Long openingId, Long departmentId, Long assignmentId, Long ownerId,
                 Long seatId, Integer seatNo, String title, String location, String seatLocation, String status, boolean confidential) {
        public Terms blocked() {
            return new Terms(companyId, openingId, departmentId, assignmentId, ownerId, seatId, seatNo, title,
                    location, seatLocation, "BLOCKED", confidential);
        }
    }
    List<Terms> terms(List<Long> seats, boolean lock);

    record PriorDuty(Long objectId, String type, Long handler, String status) {
        public boolean allows(Long assignment) {
            return "OFFER".equals(type) && "PENDING".equals(status) && assignment != null && assignment.equals(handler);
        }
    }
    java.util.Map<Long, PriorDuty> priorDuties(Long company, List<Long> offers);

    record Reservation(Long occupationId, java.time.Instant occupiedAt) {}
    Reservation occupy(Terms seat, Long offerId, Long contentVersion);
    record Claim(Long company, Long seat, Long offer, Long content, Long occupation, java.time.Instant at) {}
    boolean frozen(Long seat);
    boolean active(Claim claim);
    void settle(Claim claim, boolean fill);
    void recordArrival(Long company, Long opening, Long onboarding, java.time.Instant recorded);
    void reviseOccupied(Long company, Long opening, Long seat);
}
