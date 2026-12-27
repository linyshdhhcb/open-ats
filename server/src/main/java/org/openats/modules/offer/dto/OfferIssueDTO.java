package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferIssueDTO extends OfferInput {
    @NotNull @Positive private Long offerId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long contentVersion;
    @NotBlank @Size(max = 64) private String ruleVersion;
    @NotBlank @Size(max = 64) private String requestId;
}
