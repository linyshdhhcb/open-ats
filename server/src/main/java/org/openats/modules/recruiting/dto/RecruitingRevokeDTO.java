package org.openats.modules.recruiting.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecruitingRevokeDTO extends RecruitingInput {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long assignmentId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 200) private String reason;
}
