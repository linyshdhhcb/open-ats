package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OpeningQueryDTO extends OpeningInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long departmentId;
    @Positive private Long ownerEmployeeId;
    private Boolean confidential;
    @Pattern(regexp = "ACCEPTING|STOPPED|CLOSED") private String intakeStatus;
    @Size(max = 100) private String keyword;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
