package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record CaseEventVO(Long decisionVersion, String decision,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) Instant occurredAt,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) Instant recordedAt) {}
