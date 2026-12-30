package org.openats.modules.recruiting.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties.Approval;

/** The same positive policy gates the picker, newly delegated actions and existing assignments. */
final class RecruitingRolePolicy {
    private RecruitingRolePolicy() {}

    static final Map<String, String> CONFIG_PERMISSIONS = Map.ofEntries(
            Map.entry("BRAND_CONFIG", "application:brand"),
            Map.entry("FORM_READ", "application:formRead"), Map.entry("FORM_EDIT", "application:formEdit"),
            Map.entry("FORM_PUBLISH", "application:formPublish"),
            Map.entry("FLOW_READ", "application:flowRead"), Map.entry("FLOW_EDIT", "application:flowEdit"),
            Map.entry("FLOW_PUBLISH", "application:flowPublish"), Map.entry("FLOW_RETIRE", "application:flowRetire"),
            Map.entry("TEMPLATE_QUERY", "opening:templateQuery"), Map.entry("TEMPLATE_SAVE", "opening:templateSave"));

    private static final Set<String> SHARED = Set.of(
            "PRIVACY_REGISTER", "TRANSFER_EXPORT", "OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_BIND_FLOW",
            "OPENING_REVISE_JD", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE",
            "OPENING_FREEZE_SEAT", "OPENING_UNFREEZE_SEAT", "OPENING_CLOSE",
            "OPENING_REOPEN", "OPENING_RESOLVE_DISPOSITION");
    private static final Map<String, Set<String>> ACTIONS = Map.of(
            "R03", sharedWith("PRIVACY_REVIEW", "PRIVACY_ASSIGN", "PRIVACY_EXECUTE", "PRIVACY_DOWNLOAD",
                    "PRIVACY_POLICY", "OPENING_REASSIGN", "OFFER_REASSIGN", "OPENING_REASSIGN_DISPOSITION"),
            "R04", sharedWith("APPLICATION_MIGRATE", "APPLICATION_MIGRATE_REVERT", "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE", "APPLICATION_ADVANCE",
                    "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "OFFER_READ", "OFFER_CREATE",
                    "SALARY_WRITE", "OFFER_ISSUE", "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "ONBOARD_EXPORT",
                    "APPLICATION_RETURN_STAGE", "APPLICATION_ELIMINATE", "APPLICATION_REACTIVATE",
                    "APPLICATION_WITHDRAW", "APPLICATION_PAUSE", "APPLICATION_RESUME",
                    "APPLICATION_CASE_READ", "APPLICATION_CASE_CREATE", "APPLICATION_CASE_DECISION",
                    "APPLICATION_CORRECT", "APPLICATION_METRIC_ADJUST"),
            "R11", Set.of("OFFER_APPROVE"),
            "R09", Set.of("INTERVIEW_RESULT", "INTERVIEW_ATTENDANCE"));
    private static final Set<String> FIELDS = Set.of("CONTACT", "SALARY");

    private static Set<String> sharedWith(String... actions) {
        return Stream.concat(SHARED.stream(), Stream.of(actions)).collect(Collectors.toUnmodifiableSet());
    }

    static List<String> actions(String role, Approval approved) {
        var options = ACTIONS.getOrDefault(role, Set.of());
        if ("R09".equals(role) && !approved.getActions().contains("INTERVIEW_RESULT")) return List.of();
        return options.stream().filter(approved.getActions()::contains).sorted().toList();
    }

    static List<String> fields(String role, Approval approved) {
        if ("R11".equals(role)) return approved.getFields().contains("SALARY") ? List.of("SALARY") : List.of();
        if (!"R03".equals(role) && !"R04".equals(role)) return List.of();
        return FIELDS.stream().filter(approved.getFields()::contains).sorted().toList();
    }

    static boolean allowed(String role, Long target, List<String> actions, List<String> fields, Approval approved) {
        if (actions.contains("TRANSFER_EXPORT") && (!approved.getTransferEmployeeIds().contains(target)
                || approved.getTransferRecipient() == null || approved.getTransferRecipient().isBlank())) return false;
        if (actions.isEmpty() || new HashSet<>(actions).size() != actions.size()
                || new HashSet<>(fields).size() != fields.size()
                || !ACTIONS.getOrDefault(role, Set.of()).containsAll(actions)
                || !FIELDS.containsAll(fields)
                || !approved.getActions().containsAll(actions) || !approved.getFields().containsAll(fields)) {
            return false;
        }
        return switch (role) {
            case "R03" -> approved.getManagerEmployeeIds().contains(target)
                    && (actions.stream().noneMatch(a -> a.startsWith("PRIVACY_") && !"PRIVACY_REGISTER".equals(a))
                    || approved.getPrivacyEmployeeIds().contains(target));
            case "R04" -> true;
            case "R11" -> approved.getApproverEmployeeIds().contains(target) && fields.equals(List.of("SALARY"));
            case "R09" -> approved.getInterviewerEmployeeIds().contains(target)
                    && actions.contains("INTERVIEW_RESULT") && fields.isEmpty();
            default -> false;
        };
    }
}
