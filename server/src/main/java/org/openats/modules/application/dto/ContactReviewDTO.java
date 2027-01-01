package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;

public interface ContactReviewDTO {
    record Start(@NotNull @Positive Long applicationId, @NotBlank @Email @Size(max=120) String email,
                 @NotNull @Pattern(regexp="IN_PERSON|KNOWN_CHANNEL") String basis) {}
    record ListInput(@NotNull @Positive Long companyId) {}
    record Decision(@NotNull @Positive Long companyId, @NotNull @Positive Long applicationId,
                    @NotNull @Positive Long version, @NotNull Boolean approve) {}
    record Claim(@NotBlank @Size(max=64) String ticket, @Size(max=64) String proof) {}
}
