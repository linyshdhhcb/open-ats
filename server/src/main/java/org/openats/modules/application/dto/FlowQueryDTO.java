package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FlowQueryDTO extends ApplicationInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long openingId;
    @Positive private Long departmentId;
    @Size(max = 100) private String keyword;
    @Pattern(regexp = "DRAFT|PUBLISHED|RETIRED") private String status;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
