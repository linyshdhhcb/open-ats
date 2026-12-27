package org.openats.modules.offer.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OfferVO(Long offerId, Long openingId, Long applicationId, Long seatId, Integer seatNo,
                      String title, String departmentName, String location, String amount, String currency,
                      String period, String agreedDate, Long version, Long contentVersion, String status,
                      boolean termsChanged, boolean ruleMatched, String ruleVersion, boolean canIssue,
                      Long occupationId, @com.fasterxml.jackson.annotation.JsonFormat(shape =
                      com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) java.time.Instant issuedAt) {}
