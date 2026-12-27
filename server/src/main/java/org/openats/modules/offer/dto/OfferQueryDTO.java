package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferQueryDTO extends OfferInput {
    @NotNull @Positive private Long companyId;
    @Positive private Long openingId;
    @Pattern(regexp = "PENDING_RELEASE|RELEASED|PENDING_ARRIVAL|ARRIVED") private String workStatus;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
