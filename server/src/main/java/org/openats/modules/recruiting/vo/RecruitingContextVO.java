package org.openats.modules.recruiting.vo;

import java.util.List;

public record RecruitingContextVO(List<Company> companies) {
    public record Company(Long companyId, String companyName, List<Long> departmentIds,
                          List<AssignmentVO> assignments) {}
}
