package org.openats.modules.opening.vo;

import lombok.Data;

@Data
public class DispositionVO {
    private String objectType;
    private Long objectId;
    private Long objectVersion;
    private String objectDigest;
    private String decision;
    private Long handlerAssignmentId;
    private Long caseId;
    private String resolutionRef;
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private java.time.Instant resolvedAt;
    private String status;
    private Long dispositionId;
    private Long version;
    private Long periodId;
    private String state;
    private java.util.List<String> decisionOptions;
    private boolean canResolve;
    private boolean canReassign;
    private Long nextHandlerAssignmentId;
}
