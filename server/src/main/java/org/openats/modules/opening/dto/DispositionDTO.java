package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DispositionDTO extends ClosureCommandDTO {
    @NotNull @Positive private Long dispositionId;
    @Positive private Long nextHandlerAssignmentId;
    @Size(max = 120) private String resolutionRef;
}
