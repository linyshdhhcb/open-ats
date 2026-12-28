package org.openats.modules.opening.vo;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Data;

@Data
public class SeatVO {
    @com.fasterxml.jackson.annotation.JsonIgnore private Long openingId;
    @com.fasterxml.jackson.annotation.JsonIgnore private Long occupationId;
    @com.fasterxml.jackson.annotation.JsonIgnore private Long offerId;
    @com.fasterxml.jackson.annotation.JsonIgnore private Long arrivalId;
    @com.fasterxml.jackson.annotation.JsonIgnore private Long ownerAssignmentId;
    private Long seatId;
    private Long version;
    private boolean frozen;
    private Long freezeId;
    private String groupCode;
    private boolean anomaly;
    private boolean available;
    private java.util.List<SeatFreezeVO> freezes;
    private Integer seatNo;
    private String status;
    private String seatType;
    private Long ownerEmployeeId;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Instant openedAt;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate targetDate;
}
