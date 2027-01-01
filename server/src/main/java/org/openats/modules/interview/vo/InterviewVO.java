package org.openats.modules.interview.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record InterviewVO(Long interviewId, Long participationId, Long applicationId, Long openingId,
        Long interviewerEmployeeId, String candidateName, String openingTitle, String interviewerName,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant startsAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant endsAt, String zoneId,
        @JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate localDate, String location, String attendance,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant actualAt, boolean evaluated, String conclusion,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant evaluatedAt, Long version,
        boolean canAttend, boolean canEvaluate, Long visitId, Integer flowVersion, boolean currentVisit, boolean issuedVisit, int roundNo, String participantRole, Long arrangementVersion, boolean canManage, boolean canReadSummary,
        boolean reviewWaived, org.openats.modules.application.api.Questionnaires.Snapshot questionnaire,
        com.fasterxml.jackson.databind.JsonNode formAnswers, com.fasterxml.jackson.databind.JsonNode draft, boolean canCorrect) {}
