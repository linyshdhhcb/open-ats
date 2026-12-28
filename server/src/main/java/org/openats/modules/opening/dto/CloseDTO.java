package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CloseDTO extends ClosureCommandDTO {
    @NotBlank @Pattern(regexp = "[0-9a-f]{64}") private String previewDigest;
    @NotNull @jakarta.validation.Valid private java.util.List<@NotNull Choice> dispositions;

    public record Choice(@NotBlank String objectType, @NotNull @Positive Long objectId, @Positive Long objectVersion,
                         @NotBlank String objectDigest, @NotBlank String decision, @Positive Long handlerAssignmentId,
                         @Positive Long caseId, @Size(max = 120) String resolutionRef) {}
}
