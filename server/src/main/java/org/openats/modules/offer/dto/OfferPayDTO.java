package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferPayDTO extends OfferInput {
    @Pattern(regexp="[A-Z][A-Z0-9_]{0,39}") private String templateCode;
    @Positive private Integer templateRevision;
    @Min(1) private Integer validDays = 7;
    @jakarta.validation.Valid @NotNull @Size(max=100)
    private java.util.List<@NotNull Item> items = java.util.List.of();
    public record Item(@NotNull @Pattern(regexp="[A-Z][A-Z0-9_]{0,39}") String code,
                       @NotNull @Positive Integer revision,
                       @NotNull @Pattern(regexp="[0-9]{1,10}([.][0-9]{1,2})?") String amount,
                       @NotNull @Pattern(regexp="[A-Z]{3}") String currency,
                       @NotNull @Pattern(regexp="MONTH|YEAR") String period) {}
    @NotNull @Pattern(regexp = "[0-9]{1,10}([.][0-9]{1,2})?") private String amount;
    @NotNull @Pattern(regexp = "[A-Z]{3}") private String currency;
    @NotNull @Pattern(regexp = "MONTH|YEAR") private String period;
    @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") private String agreedDate;
}
