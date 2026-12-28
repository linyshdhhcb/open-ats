package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResumeDTO extends StageVisitDTO {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Positive private Long pauseId;
    @NotBlank @Size(max = 120) @Pattern(regexp = "[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}._-]*")
    private String evidenceRef;
}
