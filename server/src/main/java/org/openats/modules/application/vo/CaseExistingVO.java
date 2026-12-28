package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;

public record CaseExistingVO(Long applicationId, Long version,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate appliedDate, String stage) {}
