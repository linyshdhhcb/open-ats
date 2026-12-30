package org.openats.modules.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class FlowMigrationDTO {
    private FlowMigrationDTO() {}

    public record Preview(@NotNull @Positive Long openingId, @PositiveOrZero Long after,
                          @Size(max=50) List<@NotNull @Positive Long> ids) {}

    public record Mapping(@NotNull @Positive Long applicationId, @NotNull @Positive Long version,
                          @NotNull @Positive Long visitId, @NotNull @Positive Integer sourceFlow,
                          @NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{0,23}") String sourceStage,
                          @NotNull @Positive Integer targetFlow,
                          @NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{0,23}") String targetStage,
                          @Positive Long compensates) {}

    public record Command(@NotNull @Positive Long openingId,
                          @NotEmpty @Size(max=50) List<@Valid @NotNull Mapping> mappings,
                          @NotBlank @Size(max=64) String requestId,
                          @NotBlank @Pattern(regexp="[0-9a-f]{64}") String previewDigest,
                          @NotBlank @Size(max=200) String reason) {}
}
