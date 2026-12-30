package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.util.Map;

public record BrandDTO(@Positive @NotNull Long companyId) {
    public record Publish(@Positive @NotNull Long companyId, @NotBlank @Size(max=64) String requestId,
                          @NotNull @Pattern(regexp="[0-9a-f]{64}") String digest,
                          @NotNull @Size(max=22) Map<String, @NotNull @Size(max=2000) String> site) {}
}
