package org.openats.modules.opening.vo;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Data;

@Data
public class SeatVO {
    private Long seatId;
    private Integer seatNo;
    private String status;
    private String seatType;
    private Long ownerEmployeeId;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Instant openedAt;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate targetDate;
}
