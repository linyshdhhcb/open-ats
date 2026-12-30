package org.openats.modules.workbench.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record WorkDeadlineDTO(@NotNull @Positive Long companyId,
                              @NotBlank @Size(max=100) String itemKey,
                              @NotNull @Positive Long ownerId,
                              @NotNull Instant dueAt, Instant expectedDueAt) {
    @JsonAnySetter
    public void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的工作期限字段");
    }
}
