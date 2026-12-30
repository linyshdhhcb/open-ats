package org.openats.modules.interview.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewQueryDTO extends InterviewInput {
    @Positive private Long interviewId;
    @NotNull @Positive private Long companyId;
    private java.time.Instant from;
    private java.time.Instant to;
    @NotNull @Min(1) @Max(1000000) private Integer pageNum;
    @NotNull @Min(1) @Max(100) private Integer pageSize;
}
