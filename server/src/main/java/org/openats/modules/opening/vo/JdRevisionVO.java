package org.openats.modules.opening.vo;

public record JdRevisionVO(Long openingId, Integer revisionNo, Long templateId, Integer templateRevisionNo,
        String bodyFormat, String responsibilities, String requirements,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        java.time.Instant effectiveAt) {}
