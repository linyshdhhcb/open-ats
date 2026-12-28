package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CaseDetailDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Pattern(regexp = "SOURCE|TARGET") private String side;
    @NotNull @Positive private Long caseId;
}
