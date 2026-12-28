package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ReferralDTO {
    private ReferralDTO() {}
    public record Lead(@NotNull @Positive Long publication, @NotNull @Pattern(regexp="[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}") String request,
                       @NotBlank @Size(max=80) String name, @NotBlank @Email @Size(max=120) String email) {}
    public record Verify(@NotNull @Positive Long id, @NotNull Boolean accepted,
                         @Positive Long application, Boolean separate, @Size(max=10000) String resume,
                         @NotBlank @Size(max=120) String evidence) {}
    public record Decision(@NotNull @Positive Long id, @Positive int version,
                           @NotBlank @Size(max=240) String reason) {}
    public record Reward(@NotNull @Positive Long id, @Positive int version,
                         @NotNull @Pattern(regexp="ELIGIBLE|DENIED|PAID|REVERSED") String action,
                         @NotNull @DecimalMin("0") @Digits(integer=12,fraction=2) BigDecimal amount,
                         @NotNull @Pattern(regexp="[A-Z]{3}") String currency,
                         @NotBlank @Size(max=120) String receipt) {}
}
