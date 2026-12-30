package org.openats.modules.application.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BoardQueryDTO extends ResumeQueryDTO {
    @jakarta.validation.constraints.Positive private Long applicationId;
    @Pattern(regexp = "[A-Z][A-Z0-9_]{0,23}") private String stage;
    private Boolean paused;
    @Pattern(regexp = "SCHEDULE|DRAFT") private String capability;
    @jakarta.validation.constraints.Positive private Integer flowVersion;
}
