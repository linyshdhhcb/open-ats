package org.openats.modules.recruiting.config;

import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 本地部署的核准名单。未配置时禁止初始化与委派。 */
@Data
@Component
@ConfigurationProperties(prefix = "openats.recruiting")
public class RecruitingApprovalProperties {
    private List<Approval> approvals = List.of();

    @Data
    public static class Approval {
        private String approvalRef;
        private String companyName;
        private Long adminEmployeeId;
        private List<Long> departmentIds = List.of();
        private List<Long> memberEmployeeIds = List.of();
        private List<Long> managerEmployeeIds = List.of();
        private List<Long> transferEmployeeIds = List.of();
        private String transferRecipient;
        private List<Long> privacyEmployeeIds = List.of();
        private List<Long> approverEmployeeIds = List.of();
        private List<Long> interviewerEmployeeIds = List.of();
        /** R02 configuration scope only; never delegated as a business assignment. */
        private List<String> configActions = List.of();
        private List<String> actions = List.of();
        private List<String> fields = List.of();
    }
}
