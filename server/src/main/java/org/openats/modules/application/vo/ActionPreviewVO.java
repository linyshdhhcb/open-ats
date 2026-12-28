package org.openats.modules.application.vo;

import java.util.List;

public record ActionPreviewVO(boolean allowed, List<String> blockers, List<String> warnings,
                              List<BoardFlowVO.Target> targets, List<BoardFlowVO.Reason> reasons,
                              boolean withdrawalPending, Long handlerAssignmentId, Long pauseId,
                              String resumeCondition,
                              @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING,
                                      pattern = "yyyy-MM-dd") java.time.LocalDate reviewDate,
                              List<org.openats.modules.application.api.PauseWork.Disposition> dispositions) {
    public ActionPreviewVO(boolean allowed, List<String> blockers, List<String> warnings,
                           List<BoardFlowVO.Target> targets, List<BoardFlowVO.Reason> reasons, boolean pending) {
        this(allowed, blockers, warnings, targets, reasons, pending, null, null, null, null, List.of());
    }
}
