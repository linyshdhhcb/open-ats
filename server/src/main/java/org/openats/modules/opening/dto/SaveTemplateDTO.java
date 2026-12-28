package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SaveTemplateDTO extends OpeningInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long templateId;
    @NotNull @Min(0) private Integer expectedVersion;
    @NotNull @Pattern(regexp = "COMPANY|DEPARTMENT") private String scope;
    @Positive private Long departmentId;
    @NotBlank @Size(max = 100) private String name;
    @NotNull @Pattern(regexp = "ACTIVE|DISABLED") private String status;
    @NotNull @Pattern(regexp = "PLAIN|MARKDOWN") private String bodyFormat;
    @NotBlank @Size(max = 20000) private String responsibilities;
    @NotBlank @Size(max = 20000) private String requirements;
    @NotBlank @Size(max = 64) private String requestId;
}
