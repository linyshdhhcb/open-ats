package org.openats.modules.opening.vo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class OpeningVO {
    private Long openingId;
    private Long companyId;
    private Long departmentId;
    private String title;
    private String location;
    private Long ownerEmployeeId;
    private Long ownerAssignmentId;
    private int seatCount;
    private int availableCount;
    private Long version;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Instant openedAt;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate targetDate;
    private List<SeatVO> seats;
}
