package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BindFlowDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long flowRevisionId;
    @NotBlank @Size(max = 64) private String requestId;
}
