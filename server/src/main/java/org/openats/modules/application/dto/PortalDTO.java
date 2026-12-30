package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;

public final class PortalDTO {
    public record Book(@jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive Long optionId, Long previous, @jakarta.validation.constraints.Positive Long arrangementVersion) {}
    private PortalDTO() {}

    public record Draft(@NotNull @Positive Long publicationId,
                        @NotBlank @Email @Size(max = 120) String email) {}
    public record Reference(@NotBlank @Size(max = 64) String reference) {}
    public record Verification(@NotBlank @Size(max = 64) String reference,
                               @NotBlank @Size(max = 64) String proof) {}
    public record Change(@NotBlank @Email @Size(max = 120) String email) {}
    public record Confirmation(@NotBlank @Size(max = 64) String oldProof,
                               @NotBlank @Size(max = 64) String newProof) {}
    public record Consent(@NotNull Boolean granted, @NotBlank String purpose, @NotBlank String noticeVersion,
                          @NotNull @PositiveOrZero Long expectedEvent) {}
}
