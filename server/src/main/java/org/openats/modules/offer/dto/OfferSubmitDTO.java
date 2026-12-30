package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferSubmitDTO extends OfferInput {
    @NotNull @Positive private Long offerId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long contentVersion;
    @NotNull @Positive private Long reviewerAssignment;
    @NotNull @PositiveOrZero private Integer roundNo;
    @NotNull @PositiveOrZero private Long taskVersion;
    @NotBlank @Size(max=64) private String ruleVersion;
    @NotBlank @Size(max=64) private String requestId;
    @NotBlank @Size(max=200) private String reason;
}
