package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OpeningReassignDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long previousAssignmentId;
    @NotNull @Positive private Long ownerEmployeeId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 200) private String reason;
    @NotBlank @Size(max = 64) private String requestId;
}
