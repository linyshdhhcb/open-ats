package org.openats.modules.opening.vo;

public record TemplateVO(Long companyId, Long templateId, Integer revisionNo, Long departmentId,
        String name, String bodyFormat, String responsibilities, String requirements, String status,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        java.time.Instant createdAt) {}
