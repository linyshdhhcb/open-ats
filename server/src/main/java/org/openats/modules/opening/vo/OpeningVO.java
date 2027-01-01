package org.openats.modules.opening.vo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class OpeningVO {
    @com.fasterxml.jackson.annotation.JsonIgnore private Instant lastClosedAt;
    private Long openingId;
    private Long companyId;
    private Long departmentId;
    private String title;
    private String location;
    private Long ownerEmployeeId;
    private Long ownerAssignmentId;
    private Long flowRevisionId;
    private Integer flowVersion;
    private String flowName;
    private Integer jdRevisionNo;
    private List<JdRevisionVO> jdHistory;
    public record PublishedForm(String code, int revision, String definition) {}
    private List<PublishedForm> publishedForms;
    private boolean payRequired;
    private boolean confidential;
    private boolean needsReassignment;
    private String intakeStatus;
    private Long periodId;
    private Integer periodNo;
    private List<OpeningPeriodVO> periods;
    private int effectiveCount;
    private int idleCount;
    private int waitingResponseCount;
    private int pendingArrivalCount;
    private int pendingReleaseCount;
    private int frozenCount;
    private int arrivedCount;
    private String fullNoticeStatus;
    private Long fullFactId;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Instant fullNotifiedAt;
    private List<String> allowedActions;
    private List<OpeningEventVO> timeline;
    private int seatCount;
    private int availableCount;
    private Long version;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Instant openedAt;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate targetDate;
    private List<SeatVO> seats;
}
