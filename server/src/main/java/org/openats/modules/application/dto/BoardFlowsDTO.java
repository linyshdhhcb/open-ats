package org.openats.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BoardFlowsDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
}
