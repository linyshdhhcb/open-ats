package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class TalentDTO {
    private TalentDTO() {}
    public record Query(@NotNull @Positive Long company) {}
    public record Key(@NotNull @Positive Long id) {}
    public record Labels(@NotNull @Positive Long id, @NotBlank @Size(max=64) String category,
                         @NotNull @Size(max=10) List<@NotBlank @Size(max=24) @Pattern(regexp="[^,，]+") String> tags) {}
    public record Star(@NotNull @Positive Long id, @NotNull Boolean value) {}
    public record ShareInput(@NotNull @Positive Long id, @NotNull @Positive Long employee,
                             @NotNull @Future Instant until, @NotNull Boolean download) {}
    public record Remove(@NotNull @Positive Long id, @NotNull @Positive Long employee) {}
    public record Plan(@NotNull @Positive Long id, @NotNull @Positive Long opening, @NotNull @Future Instant until) {}
    public record Verify(@NotNull @Positive Long id, @NotNull @Positive Long invite, @NotNull Boolean accepted,
                         @NotBlank @Size(max=120) String evidence) {}
    public record Convert(@NotNull @Positive Long id, @NotNull @Positive Long invite) {}
}
