package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CaseTargetsDTO extends ApplicationInput {
    @Pattern(regexp = "TRANSFER|CORRECTION") private String caseType;
    @NotNull @Positive private Long sourceApplicationId;
    @NotNull @Positive private Long sourceVersion;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
    @Size(max = 100) private String keyword;
}
