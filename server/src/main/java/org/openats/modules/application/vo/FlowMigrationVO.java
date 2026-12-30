package org.openats.modules.application.vo;

import java.util.List;
import java.util.Map;

public final class FlowMigrationVO {
    private FlowMigrationVO() {}

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Row(Long applicationId, Long version, Long visitId, Integer sourceFlow, String sourceStage,
                      Integer targetFlow, String targetStage, Long compensates, String blocker) {}
    public record Preview(List<Row> rows, int eligible, boolean allowed, Long next, String digest,
                          Map<Integer,Map<String,String>> stageLabels) {}
    public record Receipt(Long itemId, String batchId, Long applicationId, Integer sourceFlow, Integer targetFlow,
                          Long sourceVisitId, Long targetVisitId, Long versionBefore, Long versionAfter, Long compensates) {}
}
