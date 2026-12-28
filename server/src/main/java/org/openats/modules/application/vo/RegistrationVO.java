package org.openats.modules.application.vo;

public record RegistrationVO(Long applicationId, Long version, String stage, Integer flowVersion, Long visitId, boolean withdrawalPending, Long pauseId) {}
