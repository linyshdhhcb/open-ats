package org.openats.modules.interview.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewReceiptEntity {
    private Long companyId;
    private Long actorId;
    private Long assignmentId;
    private String command;
    private String requestId;
    private String contentDigest;
    private Integer digestVersion = 1;
    private Long interviewId;
    private Long participationId;
    private Long version;
}
