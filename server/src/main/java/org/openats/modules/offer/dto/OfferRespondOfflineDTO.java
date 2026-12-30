package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OfferRespondOfflineDTO extends OfferActionDTO {
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    @Positive private Integer issueSeq;
    @NotNull @Pattern(regexp = "ACCEPT|REJECT") private String decision;
    @NotNull private java.time.Instant respondedAt;
}
