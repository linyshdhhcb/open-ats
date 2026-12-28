package org.openats.modules.application.entity;

import lombok.Data;

@Data
public class FlowEntity {
    private Long companyId;
    private Long flowRevisionId;
    private String flowKey;
    private Integer flowVersion;
    private String name;
    private String status;
    private Long version;
    private String definition;
    private Long publishedBy;
    private java.time.Instant publishedAt;
    private Long retiredBy;
    private java.time.Instant retiredAt;
}
