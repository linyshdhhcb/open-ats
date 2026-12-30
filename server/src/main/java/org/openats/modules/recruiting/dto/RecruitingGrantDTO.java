package org.openats.modules.recruiting.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecruitingGrantDTO extends RecruitingInput {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long employeeId;
    @Positive private Long departmentId;
    @NotBlank @Size(max = 64) private String approvalRef;
    @NotNull @Pattern(regexp = "R03|R04|R09|R11") private String roleCode = "R04";
    @NotEmpty @Size(max = 52) private List<@NotBlank @Size(max = 48) String> actions;
    @NotNull @Size(max = 2) private List<@NotBlank String> fields = List.of();
    private java.time.Instant validUntil;
}
