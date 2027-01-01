package org.openats.modules.recruiting.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties.Approval;
import org.openats.modules.recruiting.constant.RecruitingCatalog;

import static org.openats.modules.recruiting.constant.RecruitingCatalog.ACTIONS;
import static org.openats.modules.recruiting.constant.RecruitingCatalog.FIELDS;

/** The same positive policy gates the picker, newly delegated actions and existing assignments. */
final class RecruitingRolePolicy {
    private RecruitingRolePolicy() {}

    static final Map<String, String> CONFIG_PERMISSIONS = RecruitingCatalog.CONFIG_PERMISSIONS;

    static List<String> actions(String role, Approval approved) {
        var options = ACTIONS.getOrDefault(role, Set.of());
        if ("R09".equals(role) && !approved.getActions().contains("INTERVIEW_RESULT")) return List.of();
        return options.stream().filter(approved.getActions()::contains).sorted().toList();
    }

    static List<String> fields(String role, Approval approved) {
        if (actions(role, approved).isEmpty()) return List.of();
        return FIELDS.getOrDefault(role, Set.of()).stream().filter(approved.getFields()::contains).sorted().toList();
    }

    static boolean allowed(String role, Long target, List<String> actions, List<String> fields, Approval approved) {
        if (actions.contains("TRANSFER_EXPORT") && (!approved.getTransferEmployeeIds().contains(target)
                || approved.getTransferRecipient() == null || approved.getTransferRecipient().isBlank())) return false;
        if (actions.isEmpty() || new HashSet<>(actions).size() != actions.size()
                || new HashSet<>(fields).size() != fields.size()
                || !ACTIONS.getOrDefault(role, Set.of()).containsAll(actions)
                || !FIELDS.getOrDefault(role, Set.of()).containsAll(fields)
                || !approved.getActions().containsAll(actions) || !approved.getFields().containsAll(fields)) {
            return false;
        }
        return switch (role) {
            case "R03" -> approved.getManagerEmployeeIds().contains(target)
                    && (actions.stream().noneMatch(a -> a.startsWith("PRIVACY_") && !"PRIVACY_REGISTER".equals(a))
                    || approved.getPrivacyEmployeeIds().contains(target));
            case "R04", "R06", "R07", "R08" -> true;
            case "R11" -> approved.getApproverEmployeeIds().contains(target) && fields.equals(List.of("SALARY"));
            case "R09" -> approved.getInterviewerEmployeeIds().contains(target)
                    && actions.contains("INTERVIEW_RESULT") && fields.isEmpty();
            default -> false;
        };
    }
}
