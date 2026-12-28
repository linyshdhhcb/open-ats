package org.openats.modules.opening.vo;

public record OpeningPreviewVO(boolean allowed, java.util.List<String> blockers,
                               Long ownerEmployeeId, boolean confidential) {}
