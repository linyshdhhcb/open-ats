package org.openats.modules.application.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlowVO(Long companyId, Long flowRevisionId, String flowKey, Integer flowVersion,
                     String name, String status, Long version, JsonNode definition, Long publishedBy,
                     String publishedAt, Long retiredBy, String retiredAt) {}
