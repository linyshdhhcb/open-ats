package org.openats.modules.opening.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import lombok.Data;

@Data
public class SeatFreezeVO {
    @JsonIgnore private Long seatId;
    private Long freezeId;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant startedAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant endedAt;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Long endedBy;
    private String freezeReason;
    private String unfreezeReason;
}
