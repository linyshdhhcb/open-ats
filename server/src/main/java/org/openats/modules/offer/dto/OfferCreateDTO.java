package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferCreateDTO extends OfferPayDTO {
    @Positive private Long reviseOfferId;
    @Positive private Long draftVersion;
    @Positive private Long contentVersion;
    @NotNull @Positive private Long applicationId;
    @Positive private Long visitId;
    @Positive private Integer flowVersion;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long seatId;
    @NotBlank @Size(max = 64) private String requestId;
}
