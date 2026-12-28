package org.openats.modules.application.vo;

public record CorrectionMetricVO(Long openingId, String month, long original, long revised, long delta,
                                 String correctionMonth, int correctionCount) {}
