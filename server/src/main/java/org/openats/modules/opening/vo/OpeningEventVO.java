package org.openats.modules.opening.vo;

public record OpeningEventVO(String command, String beforeStatus, String afterStatus,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        java.time.Instant completedAt) {}
