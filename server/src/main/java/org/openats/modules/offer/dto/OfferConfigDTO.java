package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;

public record OfferConfigDTO(@NotNull @Positive Long companyId,
        @NotNull @Pattern(regexp="ITEM|TEMPLATE") String kind,
        @NotNull @Pattern(regexp="[A-Z][A-Z0-9_]{0,39}") String code,
        @NotNull @PositiveOrZero Integer revision, @NotBlank @Size(max=100) String label,
        @NotNull Boolean enabled, @Pattern(regexp="MONTH|YEAR") String period,
        @NotNull Boolean required, @NotNull Boolean visible, @Size(max=10000) String body) {}
