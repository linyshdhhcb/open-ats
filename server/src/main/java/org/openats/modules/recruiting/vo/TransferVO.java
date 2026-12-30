package org.openats.modules.recruiting.vo;

import java.time.OffsetDateTime;

public record TransferVO(String packageId, String scope, String recipient, OffsetDateTime validUntil,
                         String status, OffsetDateTime deliveredAt) {}
