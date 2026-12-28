package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ActionPreviewDTO extends StageVisitDTO {
    @NotNull @Pattern(regexp = "RETURN|ELIMINATE|PAUSE|RESUME|WITHDRAW|REACTIVATE") private String action;
}
