package org.openats.modules.interview.entity;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewEntity {
    private String candidateName;
    private String openingTitle;
    private String interviewerName;
    private Long companyId;
    private Long arrangementVersion;
    private Integer roundNo;
    private String participantRole;
    private Long interviewId;
    private Long formRevisionId;
    private String formAnswers;
    private Long participationId;
    private Long openingId;
    private Long departmentId;
    private Long applicationId;
    private Long visitId;
    private Long scheduledBy;
    private Long schedulerAssignmentId;
    private Long ownerAssignmentId;
    private Long interviewerEmployeeId;
    private Long interviewerAssignmentId;
    private Instant startsAt;
    private Instant endsAt;
    private String zoneId;
    private LocalDate localDate;
    private String location;
    private String attendance;
    private Instant actualAt;
    private Instant evaluatedAt;
    private String conclusion;
    private String summaryScope;
    private boolean peerSharing;
    private String draft;
    private boolean waived;
    private Long version;
}
