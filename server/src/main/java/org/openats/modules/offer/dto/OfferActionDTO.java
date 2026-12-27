package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class OfferActionDTO extends OfferInput {
    @NotNull @Positive private Long offerId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long contentVersion;
    @NotNull @Positive private Long occupationId;
    @NotBlank @Size(max = 64) private String requestId;
    @NotBlank @Size(max = 200) private String evidence;
}
