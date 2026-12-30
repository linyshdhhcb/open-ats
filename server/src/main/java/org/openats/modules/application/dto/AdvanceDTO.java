package org.openats.modules.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.openats.modules.application.api.VisitFacts.ReviewWaiver;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdvanceDTO extends ApplicationInput {
    private List<@NotNull @Valid ReviewWaiver> reviewWaivers;
    @NotNull @Positive private Long applicationId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{0,23}") private String targetStage;
    @NotNull @Positive private Integer flowVersion;
    @NotNull @Positive private Long visitId;
    @Pattern(regexp = "[A-Z][A-Z0-9_]{0,31}") private String reasonCode;
    @NotBlank @Size(max = 64) private String requestId;
    @Size(min = 1, max = 200) @Pattern(regexp = "(?s).*\\S.*") private String reason;
}
