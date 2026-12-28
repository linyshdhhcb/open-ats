package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OpeningPreviewDTO extends OpeningInput {
    @Positive private Long flowRevisionId;
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long expectedVersion;
    @Positive private Long ownerEmployeeId;
    @Positive private Long previousAssignmentId;
    private Boolean confidential;
}
