package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OpeningChangeDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 200) private String reason;
    @NotBlank @Size(max = 64) private String requestId;
    private Boolean confidential;
}
