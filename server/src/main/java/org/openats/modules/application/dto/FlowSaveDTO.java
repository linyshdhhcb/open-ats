package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FlowSaveDTO extends ApplicationInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long flowRevisionId;
    @Positive private Long sourceRevisionId;
    @NotNull @PositiveOrZero private Long expectedVersion;
    @NotBlank @Size(max = 100) private String name;
    @NotNull private com.fasterxml.jackson.databind.JsonNode definition;
    @NotBlank @Size(max = 64) private String requestId;
}
