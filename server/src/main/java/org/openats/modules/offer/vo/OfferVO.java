package org.openats.modules.offer.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OfferVO(Long offerId, Long openingId, Long applicationId, Long seatId, Integer seatNo,
                      String title, Long departmentId, String departmentName, String location, String amount, String currency,
                      String period, String agreedDate, Long version, Long contentVersion, String status,
                      boolean termsChanged, boolean ruleMatched, String ruleVersion, boolean canIssue,
                      Long occupationId, @com.fasterxml.jackson.annotation.JsonFormat(shape =
                      com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) java.time.Instant issuedAt,
                      String workStatus, Long responseId, String respondedAt, Long handlerAssignmentId,
                      Long handlerEmployeeId, Long onboardingId, String plannedDate, String actualDate,
                      String verifiedAt, boolean canRespond, boolean canReassign, boolean canRelease,
                      boolean canConfirmArrival, Long visitId, Integer flowVersion, boolean currentVisit, boolean withdrawalPending,
                      Integer issueSeq, String deadline, String dispatchState, boolean canManageIssue,
                      boolean canCorrect, boolean canSettle, String handoff, boolean canExport, String delayReason, org.openats.modules.application.api.Joining.Plan joining) {}
