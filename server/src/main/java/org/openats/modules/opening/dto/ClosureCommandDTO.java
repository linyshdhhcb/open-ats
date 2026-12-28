package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClosureCommandDTO extends ClosurePreviewDTO {
    @NotBlank @Size(max = 200) private String reason;
    @NotBlank @Size(max = 64) private String requestId;
}
