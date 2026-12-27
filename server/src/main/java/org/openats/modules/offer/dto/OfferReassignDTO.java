package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferReassignDTO extends OfferActionDTO {
    @NotNull @Positive private Long responseId;
    @NotNull @Positive private Long previousAssignmentId;
    @NotNull @Positive private Long newEmployeeId;
}
