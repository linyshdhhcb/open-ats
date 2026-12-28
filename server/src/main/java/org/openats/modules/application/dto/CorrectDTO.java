package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CorrectDTO extends CorrectionPreviewDTO {
    @NotBlank @Pattern(regexp = "[0-9a-f]{64}") private String previewDigest;
    @jakarta.validation.Valid private CaseMaterialDTO material;
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 120) @Pattern(regexp = "[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}._-]*") private String evidenceRef;
}
