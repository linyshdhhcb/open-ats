package org.openats.modules.application.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface VisitFacts {
    record MissingReview(int roundNo, Long participationId, Long version, String reviewerName) {}
    record ReviewWaiver(@NotNull @Positive Long participationId, @NotNull @Positive Long version,
                        @NotBlank @Size(max=200) String reason) {
        public ReviewWaiver {
            if (reason != null) reason = reason.strip();
        }
    }
    record Interviews(Set<Long> scheduled, Set<Long> completed, Set<Long> pending,
                      Map<Long, List<MissingReview>> waivable) {}
    Interviews interviews(Long company, List<Long> visits);
    void recordWaivers(Long company, Long actor, String requestId, Long visit, List<ReviewWaiver> waivers);
}
