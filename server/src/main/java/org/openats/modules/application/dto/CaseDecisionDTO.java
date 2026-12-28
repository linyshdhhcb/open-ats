package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CaseDecisionDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Pattern(regexp = "SOURCE|TARGET") private String side;
    @NotNull @Positive private Long caseId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long sourceVersion;
    @NotNull @Positive private Long targetOpeningVersion;
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 120) @Pattern(regexp = "[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}._-]*") private String evidenceRef;
    @NotNull @Pattern(regexp = "VERIFY|REJECT|REVOKE|EXPIRE|ACCEPT_NEW|ACCEPT_EXISTING") private String decision;
    @Pattern(regexp = "TARGET_APPLICATION") private String intentScope;
    @Pattern(regexp = "DATE|INSTANT") private String precision;
    private java.time.LocalDate intentDate;
    private java.time.Instant intentAt;
    private java.time.Instant expiresAt;
    @Positive private Long targetApplicationId;
    @Positive private Long targetVersion;
    private Boolean independent;
    @jakarta.validation.Valid private CaseMaterialDTO material;
}
