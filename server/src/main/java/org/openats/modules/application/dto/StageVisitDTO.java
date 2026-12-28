package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class StageVisitDTO extends ApplicationInput {
    @NotNull @Positive private Long applicationId;
    @NotNull @Positive private Integer flowVersion;
    @NotNull @Positive private Long visitId;
    @NotNull @Positive private Long expectedVersion;
}
