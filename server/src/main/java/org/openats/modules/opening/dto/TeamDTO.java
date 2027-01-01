package org.openats.modules.opening.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class TeamDTO {
    private TeamDTO() {}
    public record Query(@NotNull @Positive Long companyId, @Positive Long openingId, @Positive Long applicationId) {}
    public record Write(@NotNull @Positive Long openingId, @Positive Long applicationId,
            @NotNull @Positive Long expectedVersion,
            @NotBlank @Pattern(regexp="COMMENT|FOLLOW|TASK|MEMBER|READER|DELEGATE") String kind,
            @Positive Long replaceTask, @Positive Long taskVersion,
            @Positive Long target, @Size(max=500) String body, Instant startsAt, Instant endsAt,
            @NotBlank @Size(max=64) String requestId) {}
    public record Close(@NotNull @Positive Long openingId, @Positive Long applicationId,
            @NotNull @Positive Long itemId,@NotNull @Positive Long version) {}
    public record Batch(@NotBlank @Size(max=40) String batchId, boolean preview,
            @NotEmpty @Size(max=50) List<@NotNull @Valid OpeningReassignDTO> items) {}
}
