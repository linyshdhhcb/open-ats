package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public final class GuestDTO {
    private GuestDTO() {}
    public record Start(@NotNull @Positive Long publicationId, @NotBlank @Email @Size(max=120) String email,
                        @NotNull UUID requestId, @NotNull @Pattern(regexp="[0-9a-f]{64}") String credential) {}
    public record Resume(@NotNull @Pattern(regexp="[0-9a-f]{64}") String credential) {}
}
