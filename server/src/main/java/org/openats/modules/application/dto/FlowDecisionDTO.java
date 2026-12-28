package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FlowDecisionDTO extends ApplicationInput {
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long flowRevisionId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 64) private String requestId;
}
