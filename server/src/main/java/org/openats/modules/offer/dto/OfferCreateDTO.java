package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferCreateDTO extends OfferInput {
    @NotNull @Positive private Long applicationId;
    @Positive private Long visitId;
    @Positive private Integer flowVersion;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long seatId;
    @NotNull @Pattern(regexp = "[0-9]{1,10}([.][0-9]{1,2})?") private String amount;
    @NotNull @Pattern(regexp = "[A-Z]{3}") private String currency;
    @NotNull @Pattern(regexp = "MONTH|YEAR") private String period;
    @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") private String agreedDate;
    @NotBlank @Size(max = 64) private String requestId;
}
