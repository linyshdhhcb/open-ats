package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.openats.modules.application.api.PauseWork.Disposition;

@Getter
@Setter
public class PauseDTO extends StageVisitDTO {
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{0,31}") private String reasonCode;
    @Size(max = 200) private String reasonNote;
    @NotBlank @Size(max = 200) private String resumeCondition;
    @NotNull private LocalDate reviewDate;
    @NotNull @Positive private Long handlerAssignmentId;
    @NotNull private List<@NotNull Disposition> dispositions;
}
