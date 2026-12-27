package org.openats.modules.recruiting.vo;

import java.time.Instant;
import java.util.List;

public record AssignmentVO(Long companyId, Long assignmentId, Long employeeId, String employeeName,
                           String roleCode, Long departmentId, List<String> actions, List<String> fields,
                           Instant validUntil, String status, Long version) {}
