package org.openats.modules.recruiting.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecruitingQueryDTO extends RecruitingInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long departmentId;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
