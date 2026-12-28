package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StageVisitVO {
    private Long visitId;
    private String stage;
    private String stageLabel;
    private String reasonCode;
    private String reasonLabel;
    private String exitAction;
    private Long reactivatedFromVisitId;
    private String previousStage;
    private String nextStage;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant enteredAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant exitedAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant exitRecordedAt;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Instant observedUntil;
    private Long durationSeconds;
    private long pausedSeconds;
    private long netSeconds;
    private java.util.List<PauseVO> pauses;
    private Integer flowVersion;
    private String reason;
    private String exitReason;
}
