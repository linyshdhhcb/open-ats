package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EliminateDTO extends StageVisitDTO {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{0,31}") private String reasonCode;
    @Size(max = 200) private String reason;
}
