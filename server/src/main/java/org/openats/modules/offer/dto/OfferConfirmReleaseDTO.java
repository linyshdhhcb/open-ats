package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferConfirmReleaseDTO extends OfferActionDTO {
    @NotNull @Positive private Long responseId;
    @NotNull @AssertTrue private Boolean revoked;
}
