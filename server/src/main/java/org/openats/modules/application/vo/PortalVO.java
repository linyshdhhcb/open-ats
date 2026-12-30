package org.openats.modules.application.vo;

import java.time.Instant;
import java.util.List;

public record PortalVO(String email, Long applicationId, Long publicationId, String noticeVersion,
                       List<Decision> history, String contactNoticeVersion, List<Decision> contactHistory,
                       List<Progress> progress, List<org.openats.modules.application.api.Booking.Option> options, Long activeVersion, String withdrawal, org.openats.modules.application.api.OnlineOffer.Terms offer, String supplementRequest, List<Integer> cancelledRounds, org.openats.modules.application.api.Joining.Plan joining, String offerNotice) {
    public record Progress(String label, Instant enteredAt) {}
    public record Decision(Long eventId, String action, String purpose, String noticeVersion, Instant createdAt) {}
}
