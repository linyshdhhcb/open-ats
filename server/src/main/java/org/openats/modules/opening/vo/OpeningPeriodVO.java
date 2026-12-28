package org.openats.modules.opening.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OpeningPeriodVO(Long periodId, Integer periodNo,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Instant openedAt,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt, Long closedBy) {}
