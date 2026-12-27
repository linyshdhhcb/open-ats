package org.openats.modules.recruiting.entity;

import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class AssignmentEntity {
    private Long assignmentId;
    private Long companyId;
    private Long employeeId;
    private Long memberDepartment;
    private Long departmentId;
    private String roleCode;
    private String actions;
    private String fields;
    private OffsetDateTime validUntil;
    private OffsetDateTime revokedAt;
    private Long version;
}
