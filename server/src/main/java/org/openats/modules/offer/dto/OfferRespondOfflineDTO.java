package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferRespondOfflineDTO extends OfferActionDTO {
    @NotNull @Positive private Integer issueSeq;
    @NotNull @Pattern(regexp = "ACCEPT|REJECT") private String decision;
    @NotNull private java.time.Instant respondedAt;
}
