package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.time.LocalDate;

public record BoardCardVO(Long applicationId, Long openingId, String name, String stage, Long version,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate appliedDate,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant enteredAt, boolean canAdvance,
        Integer flowVersion, Long visitId, String stageLabel, java.util.List<BoardFlowVO.Target> targets,
        java.util.List<String> allowedActions, Long terminalVisitId, boolean withdrawalPending, boolean paused,
        Long pauseId, @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate reviewDate,
        boolean needsReassignment, boolean closedPeriod, java.util.List<BoardFlowVO.Target> waiverTargets,
        java.util.List<org.openats.modules.application.api.VisitFacts.MissingReview> missingReviews) {}
