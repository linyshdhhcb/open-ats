package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClosurePreviewDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long periodId;
    @NotNull @Positive private Long expectedVersion;
}
