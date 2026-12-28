package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OpeningCreateDTO extends OpeningInput {
    @Positive private Long flowRevisionId;
    private boolean confidential;
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long departmentId;
    @NotBlank @Size(max = 100) private String title;
    @NotBlank @Size(max = 100) private String location;
    @NotNull @Positive private Long ownerEmployeeId;
    @NotNull @Min(1) @Max(100) private Integer seatCount;
    private java.time.LocalDate targetDate;
    @NotBlank @Size(max = 64) private String requestId;
}
