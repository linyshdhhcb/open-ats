package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferFollowupDTO extends OfferActionDTO {
    @NotNull @Positive private Integer issueSeq;
    @NotBlank @Pattern(regexp="WITHDRAW|CORRECT|NOTIFY|RESEND|RELEASE|DISPUTE") private String operation;
    @Size(max=64) private String ruleVersion;
    private boolean unsignedVerified;
    @jakarta.validation.Valid private OfferPayDTO replacement;
}
