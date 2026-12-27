package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferConfirmArrivalDTO extends OfferActionDTO {
    @NotNull @Positive private Long onboardingId;
    @NotNull @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") private String actualDate;
}
