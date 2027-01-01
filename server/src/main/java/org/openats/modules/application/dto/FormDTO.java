package org.openats.modules.application.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.*;

public final class FormDTO {
    private FormDTO() {}
    public record History(@NotNull @Positive Long companyId, @NotNull @Pattern(regexp="APPLICATION|INTERVIEW") String kind,
                          @NotNull @Pattern(regexp="SOCIAL|CAMPUS|INTERN|HOURLY|DEFAULT") String code, @Positive Integer before) {}
    public record Save(@NotNull @Positive Long companyId, @NotNull @Pattern(regexp="APPLICATION|INTERVIEW") String kind,
                       @NotNull @Pattern(regexp="SOCIAL|CAMPUS|INTERN|HOURLY|DEFAULT") String code,
                       @NotNull @PositiveOrZero Integer expectedRevision, @Positive Long sourceRevisionId,
                       @NotNull JsonNode definition, @NotBlank @Size(max=64) String requestId) {}
    public record Publish(@NotNull @Positive Long companyId, @NotNull @Positive Long formRevisionId,
                          @NotNull @Positive Long expectedVersion, @NotBlank @Size(max=64) String requestId) {}
}
