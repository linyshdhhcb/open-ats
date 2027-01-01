package org.openats.modules.opening.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.Set;

public record PublicationDTO(@NotNull Long openingId, @NotNull Long expectedVersion,
                             @NotNull Instant startsAt, @NotNull Instant endsAt,
                             @Valid @NotNull Content content) {
    public enum Field { EDUCATION, EXPERIENCE, PORTFOLIO }
    public enum Category { SOCIAL, CAMPUS, INTERN, HOURLY }
    public enum PayPeriod { MONTH, YEAR, HOUR }

    public record Content(@NotBlank @Size(max = 120) String title,
                          @NotBlank @Size(max = 120) String englishTitle,
                          @NotBlank @Size(max = 160) String location,
                          @NotBlank @Size(max = 10000) String description,
                          @NotBlank @Size(max = 10000) String englishDescription,
                          @NotNull Category category, @NotNull Set<@NotNull Field> requiredFields,
                          boolean resumeOptional, boolean disclosePay,
                          @Positive Integer minimum, @Positive Integer maximum,
                          @NotNull @Pattern(regexp = "CNY|USD|EUR") String currency,
                          @NotNull PayPeriod payPeriod) {
        public boolean validPay() {
            if (!disclosePay) return minimum == null && maximum == null;
            return minimum != null && maximum != null && minimum <= maximum;
        }
    }
}
