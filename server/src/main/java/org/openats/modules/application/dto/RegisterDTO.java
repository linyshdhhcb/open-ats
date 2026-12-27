package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 80) private String name;
    @Size(max = 32) @Pattern(regexp = "[0-9+() -]*") private String phone;
    @Size(max = 120) @Email private String email;
    @Size(max = 10000) private String resumeText;
    @NotNull @Pattern(regexp = "PLAIN|MARKDOWN") private String bodyFormat = "PLAIN";
    @Pattern(regexp = "[0-9a-f-]{36}") private String assetId;
    @NotNull @Pattern(regexp = "REFERRAL|EVENT|UNKNOWN") private String sourceCode;
    @NotNull @AssertTrue private Boolean intentConfirmed;
    @NotBlank @Size(max = 120) private String evidenceRef;
    @NotNull private LocalDate appliedDate;
    @NotNull @Pattern(regexp = "DATE|INSTANT") private String precision;
    private Instant appliedAt;
    @Positive private Long reuseApplicationId;
}
