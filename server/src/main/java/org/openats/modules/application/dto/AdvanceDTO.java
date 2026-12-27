package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdvanceDTO extends ApplicationInput {
    @NotNull @Positive private Long applicationId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Pattern(regexp = "INTERVIEW") private String targetStage;
    @NotBlank @Size(max = 64) private String requestId;
    @Size(min = 1, max = 200) @Pattern(regexp = "(?s).*\\S.*") private String reason;
}
