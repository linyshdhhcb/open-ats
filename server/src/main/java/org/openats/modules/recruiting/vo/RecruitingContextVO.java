package org.openats.modules.recruiting.vo;

import java.util.List;

public record RecruitingContextVO(List<Company> companies) {
    public record Company(Long companyId, String companyName, List<Long> departmentIds,
                          java.util.Map<Long, String> departmentNames, List<AssignmentVO> assignments,
                          List<String> configActions) {}
}
