package org.openats.modules.offer.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record IssueReceiptVO(Long offerId, Long version, Long contentVersion, Long occupationId,
                             @JsonFormat(shape = JsonFormat.Shape.STRING) Instant issuedAt) {}
