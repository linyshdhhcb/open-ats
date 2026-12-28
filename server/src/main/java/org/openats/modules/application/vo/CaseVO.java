package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CaseVO(Long caseId, String caseType, String status, Long version, Long sourceVersion,
                     Long targetOpeningVersion, Long sourceApplicationId, Long targetOpeningId, Long targetApplicationId,
                     @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
                     @JsonFormat(shape = JsonFormat.Shape.STRING) Instant verifiedAt,
                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate intentDate,
                     @JsonFormat(shape = JsonFormat.Shape.STRING) Instant intentAt, String precision,
                     @JsonFormat(shape = JsonFormat.Shape.STRING) Instant expiresAt,
                     List<String> allowedDecisions, List<CaseExistingVO> existing, Boolean canMetrics, Boolean createdByMe, String correctionReason,
                     Long decidedBy, @JsonFormat(shape = JsonFormat.Shape.STRING) Instant effectiveAt,
                     List<CaseEventVO> events) {}
