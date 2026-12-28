package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FlowDetailDTO extends ApplicationInput {
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long flowRevisionId;
}
