package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApplicationVO {
    private Long applicationId;
    private Long openingId;
    private String name;
    private Integer resumeVersion;
    private String sourceCode;
    private String sourceName;
    private String formSnapshot;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate appliedDate;
    private String precision;
    private String stage;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant terminalAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant terminalRecordedAt;
    private String terminalReasonCode;
    private boolean withdrawalPending;
    private boolean paused;
    private boolean needsReassignment;
    private Long pauseId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate reviewDate;
    private Long visitId;
    private Integer flowVersion;
    private String stageLabel;
    private Long version;
    private String phone;
    private String email;
    private Boolean portalReview;
    private String resumeText;
    private String bodyFormat;
    private Boolean attached;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant appliedAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant acceptedAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant createdAt;
    private String entryMode;
    private java.util.List<StageVisitVO> history;
}
