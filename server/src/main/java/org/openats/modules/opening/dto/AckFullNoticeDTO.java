package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AckFullNoticeDTO extends SeatCommandDTO {
    @NotNull @Positive private Long fullFactId;
}
