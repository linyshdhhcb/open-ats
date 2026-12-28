package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CorrectionPreviewDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Pattern(regexp = "TARGET") private String side;
    @NotNull @Positive private Long caseId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long sourceVersion;
    @NotNull @Positive private Long targetOpeningVersion;
    @NotNull @Pattern(regexp = "CORRECT_NEW|CORRECT_EXISTING") private String decision;
    @Positive private Long targetApplicationId;
    @Positive private Long targetVersion;
}
