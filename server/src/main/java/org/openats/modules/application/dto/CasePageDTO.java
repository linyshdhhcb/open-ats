package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CasePageDTO extends ApplicationInput {
    @Pattern(regexp = "TRANSFER|CORRECTION") private String caseType;
    @NotNull @Positive private Long openingId;
    @NotNull @Pattern(regexp = "SOURCE|TARGET") private String side;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
    @Pattern(regexp = "PENDING|VERIFIED|REJECTED|EXPIRED|REVOKED|ACCEPTED|CORRECTED") private String status;
}
