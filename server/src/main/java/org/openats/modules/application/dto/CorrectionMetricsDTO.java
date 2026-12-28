package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CorrectionMetricsDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long caseId;
    private java.time.Instant asOf;
}
