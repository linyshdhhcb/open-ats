package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DispositionPageDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @Positive private Long periodId;
    @Pattern(regexp = "APPLICATION|PAUSE|CASE|DRAFT|OFFER|INTERVIEW") private String objectType;
    @Pattern(regexp = "PENDING|RESOLVED") private String status;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
