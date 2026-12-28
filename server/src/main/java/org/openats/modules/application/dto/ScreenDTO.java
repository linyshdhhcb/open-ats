package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class ScreenDTO {
    private ScreenDTO() {}
    public record Dispatch(@NotNull @Positive Long applicationId, @NotNull @Positive Long visitId,
            @NotNull @Positive Long resumeId, @NotNull @PositiveOrZero Long roundId,
            @Positive Long replaceTask, @NotEmpty @Size(max=6) List<@NotNull @Positive Long> employees,
            @Size(max=8) List<@NotBlank @Size(max=32) String> summary, boolean approved) {}
    public record Rating(@NotNull @Positive Long taskId, @NotNull @Positive Long version,
            @Min(1) @Max(5) Integer score, @Size(max=500) String comment, boolean submit) {}
    public record Review(@NotNull @Positive Long applicationId, @NotNull @Positive Long roundId,
            @NotNull @Pattern(regexp="PASS|STOP|RETURN") String decision, @NotBlank @Size(max=500) String basis) {}
}
