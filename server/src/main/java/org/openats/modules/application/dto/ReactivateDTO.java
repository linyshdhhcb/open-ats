package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReactivateDTO extends StageVisitDTO {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{0,23}") private String targetStage;
    @NotBlank @Size(max = 120)
    @Pattern(regexp = "[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}._-]*", message = "请填写依据编号，不接受网址或路径")
    private String evidenceRef;
    @NotNull @PastOrPresent private java.time.Instant verifiedAt;
}
