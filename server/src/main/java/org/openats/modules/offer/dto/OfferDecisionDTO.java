package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferDecisionDTO extends OfferInput {
    @NotNull @Positive private Long offerId;
    @NotNull @Positive private Integer roundNo;
    @NotNull @Positive private Long taskVersion;
    @NotNull @Positive private Long contentVersion;
    @NotBlank @Size(max=64) private String ruleVersion;
    @NotBlank @Size(max=64) private String requestId;
    @NotNull @Pattern(regexp="APPROVED|RETURNED") private String decision;
    @Size(max=200) private String reason;
}
