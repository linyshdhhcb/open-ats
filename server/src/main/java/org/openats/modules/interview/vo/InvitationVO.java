package org.openats.modules.interview.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

public interface InvitationVO {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Row(Long interviewId, Integer roundNo, String recipient, String snapshot, Long itemId, Integer attempt,
               String status, String exclusion, boolean duplicate, boolean canRetry) {}

    record Preview(String templateVersion, List<Row> items) {}
    record Batch(Long companyId, Long batchId, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant createdAt,
                 String templateVersion, List<Row> items) {}
    record Page(List<Batch> list, long total) {}
}
