package org.openats.modules.interview.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

public record ReviewSummaryVO(int scorerCount, int submittedCount, List<Entry> entries) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Entry(long participationId, long interviewerEmployeeId, String interviewerName, boolean submitted,
                        boolean legacy, boolean waived, Integer score, String conclusion, String privateNote,
                        @JsonFormat(shape=JsonFormat.Shape.STRING) Instant submittedAt,
                        String waiverReason, Long waivedBy, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant waivedAt) {}
}
