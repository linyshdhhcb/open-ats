package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TemplateQueryDTO extends OpeningInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long openingId;
    @Positive private Long templateId;
    @Positive private Long departmentId;
    @Size(max = 100) private String keyword;
    @Pattern(regexp = "ACTIVE|DISABLED") private String status;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
