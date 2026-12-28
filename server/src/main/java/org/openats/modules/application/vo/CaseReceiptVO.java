package org.openats.modules.application.vo;

public record CaseReceiptVO(Long caseId, String status, Long version, Long targetApplicationId) {}
