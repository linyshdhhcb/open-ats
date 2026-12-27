package org.openats.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BoardQueryDTO extends ResumeQueryDTO {
    @NotNull @Pattern(regexp = "SCREENING|INTERVIEW|WAIT_RESPONSE|PENDING_ARRIVAL") private String stage;
}
