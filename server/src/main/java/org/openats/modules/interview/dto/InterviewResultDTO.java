package org.openats.modules.interview.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewResultDTO extends InterviewInput {
    @NotNull @Positive private Long participationId;
    @NotNull @Positive private Long expectedVersion;
    @NotBlank @Size(max = 64) private String requestId;
    @NotNull @Pattern(regexp = "ATTENDANCE|EVALUATION") private String operation;
    @JsonSetter(nulls = Nulls.FAIL) @Pattern(regexp = "PRESENT|ABSENT") private String attendance;
    @JsonSetter(nulls = Nulls.FAIL) private java.time.Instant actualAt;
    @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 1000) private String conclusion;
}
