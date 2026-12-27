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
    private String previousStage;
    private String nextStage;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant enteredAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant exitedAt;
    private Long durationSeconds;
    private Integer flowVersion;
    private String reason;
}
