package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FreezeSeatDTO extends SeatCommandDTO {
    @NotNull @Positive private Long seatId;
    @NotNull @Positive private Long expectedSeatVersion;
    @Positive private Long freezeId;
    @NotBlank @Size(max = 200) private String reason;
}
