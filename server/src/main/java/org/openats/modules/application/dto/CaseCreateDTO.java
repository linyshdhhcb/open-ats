package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CaseCreateDTO extends ApplicationInput {
    @NotNull @Positive private Long sourceApplicationId;
    @NotNull @Positive private Long sourceVersion;
    @NotNull @Positive private Long targetOpeningId;
    @NotNull @Positive private Long targetOpeningVersion;
    @NotNull @Pattern(regexp = "TRANSFER|CORRECTION") private String caseType;
    @Size(max = 200) private String correctionReason;
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 120) @Pattern(regexp = "[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}._-]*") private String evidenceRef;
}
