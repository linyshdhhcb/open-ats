package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.time.LocalDate;

public record BoardCardVO(Long applicationId, Long openingId, String name, String stage, Long version,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate appliedDate,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant enteredAt, boolean canAdvance) {}
