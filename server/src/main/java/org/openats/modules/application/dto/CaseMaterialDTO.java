package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CaseMaterialDTO extends ApplicationInput {
    @NotBlank @Size(max = 80) private String name;
    @Size(max = 32) @Pattern(regexp = "[0-9+() -]*") private String phone;
    @Size(max = 120) @Email private String email;
    @Size(max = 10000) private String resumeText;
    @NotNull @Pattern(regexp = "PLAIN|MARKDOWN") private String bodyFormat;
    @Pattern(regexp = "[0-9a-f-]{36}") private String assetId;
    @NotNull @Pattern(regexp = "REFERRAL|EVENT|UNKNOWN") private String sourceCode;
}
