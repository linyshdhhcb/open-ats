package org.openats.modules.workbench.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record WorkbenchQueryDTO(
        @Positive Long companyId, @NotNull @Pattern(regexp="MINE|TEAM") String scope,
        @Pattern(regexp="SCREENING|SUPPLEMENT|INTERVIEW|REVIEW|OFFER|ARRIVAL|PRIVACY") String kind,
        @Pattern(regexp="PENDING|OVERDUE|DONE") String status,
        @Positive Long ownerId, @Size(max=100) String keyword, @Size(max=100) String itemKey,
        Instant from, Instant to,
        @NotNull @Min(1) @Max(1000000) Integer pageNum,
        @NotNull @Min(1) @Max(100) Integer pageSize) {
    @com.fasterxml.jackson.annotation.JsonAnySetter
    public void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的工作台查询字段");
    }
}
