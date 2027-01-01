package org.openats.modules.interview.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewResultDTO extends InterviewInput {
    private boolean draft;
    @Size(max=500) private String correctionReason;
    @NotNull @Positive private Long participationId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Pattern(regexp = "ATTENDANCE|EVALUATION") private String operation;
    @JsonSetter(nulls = Nulls.FAIL) @Pattern(regexp = "PRESENT|ABSENT") private String attendance;
    @JsonSetter(nulls = Nulls.FAIL) private java.time.Instant actualAt;
    @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 1000) private String conclusion;
    @Min(1) @Max(5) private Integer score;
    @JsonSetter(nulls = Nulls.FAIL) @Positive private Long formRevisionId;
    @JsonSetter(nulls = Nulls.FAIL) private JsonNode formAnswers;
    @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 1000) private String privateNote;

    @JsonSetter(value = "score", nulls = Nulls.FAIL)
    public void setScore(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToInt()) throw new IllegalArgumentException("评分须为整数");
        score = value.intValue();
    }
}
