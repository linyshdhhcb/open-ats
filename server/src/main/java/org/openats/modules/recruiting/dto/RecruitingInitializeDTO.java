package org.openats.modules.recruiting.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecruitingInitializeDTO extends RecruitingInput {
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 64) private String approvalRef;
    @NotBlank @Size(max = 100) private String companyName;
    @NotNull @Positive private Long adminEmployeeId;
    @NotEmpty @Size(max = 500) private List<@NotNull @Positive Long> departmentIds;
}
