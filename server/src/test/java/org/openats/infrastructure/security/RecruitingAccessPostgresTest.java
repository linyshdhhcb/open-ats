package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

class RecruitingAccessPostgresTest extends RecruitingPostgresFixture {
    private RecruitingApprovalProperties.Approval mainApproval() {
        return bean(RecruitingApprovalProperties.class).getApprovals().stream()
                .filter(a -> "main".equals(a.getApprovalRef())).findFirst().orElseThrow();
    }

    @Test
    void configurationRequiresCurrentAdminPolicyAndMatchingMenu() throws Exception {
        var manager = initialize();
        long company = manager.required("companyId").asLong();
        long north = initializeNorth();
        var config = bean(ConfigurationAccess.class);
        var business = bean(OpeningAccess.class);
        var approved = mainApproval();
        var tx = new TransactionTemplate(bean(PlatformTransactionManager.class));
        assertTrue(context(MANAGER).required(0).required("configActions").isEmpty());
        approved.setConfigActions(List.of("FLOW_EDIT"));
        assertTrue(context(MANAGER).required(0).required("configActions").isEmpty());
        try {
            db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,377),(43001,378)");
            assertEquals(json.valueToTree(List.of("FLOW_EDIT")), context(MANAGER).required(0).required("configActions"));
            success(send(MANAGER, "grant", grant(company, "business-only")));
            assertTrue(context(HR).required(0).required("configActions").isEmpty());
            assertTrue(business.grants(company, MANAGER).isEmpty());
            StaffTestIdentity.login(MANAGER, false, null, "application:flowEdit", "application:flowPublish");
            long adminId = manager.required("assignmentId").asLong();
            assertEquals(Long.valueOf(adminId), config.configurationGrant(company, "FLOW_EDIT"));
            assertNull(config.configurationGrant(company, "FLOW_PUBLISH"));
            assertNull(config.configurationGrant(north, "FLOW_EDIT"));
            tx.executeWithoutResult(status -> {
                assertEquals(Long.valueOf(adminId), config.lockConfigurationGrant(company, "FLOW_EDIT"));
                assertNull(config.lockConfigurationGrant(company, "OPENING_READ"));
            });
            approved.setConfigActions(List.of("FLOW_EDIT", "UNKNOWN"));
            assertNull(config.configurationGrant(company, "FLOW_EDIT"));
            approved.setConfigActions(List.of("FLOW_EDIT"));
            StaffTestIdentity.login(HR, false, null, "application:flowEdit");
            assertNull(config.configurationGrant(company, "FLOW_EDIT"));
            StaffTestIdentity.clear();
            db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id=377");
            assertTrue(context(MANAGER).required(0).required("configActions").isEmpty());
            success(send(ADMIN, "revoke", revoke(manager, "end-configuration")));
            StaffTestIdentity.login(MANAGER, false, null, "application:flowEdit");
            tx.executeWithoutResult(status -> assertNull(config.lockConfigurationGrant(company, "FLOW_EDIT")));
        } finally {
            StaffTestIdentity.clear();
            db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id IN (377,378)");
        }
    }

    @Test
    void approvedActionCapacityRoleBoundariesAndLegacyScope() throws Exception {
        long company = initialize().required("companyId").asLong();
        success(send(MANAGER, "grant", grant(company, "legacy")));
        var actions = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
                "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE", "APPLICATION_ADVANCE",
                "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "OFFER_READ", "OFFER_CREATE",
                "SALARY_WRITE", "OFFER_ISSUE", "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "ONBOARD_EXPORT",
                "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_BIND_FLOW", "OPENING_REVISE_JD",
                "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE", "OPENING_FREEZE_SEAT", "OPENING_UNFREEZE_SEAT",
                "OPENING_CLOSE", "OPENING_REOPEN", "OPENING_RESOLVE_DISPOSITION", "APPLICATION_RETURN_STAGE",
                "APPLICATION_ELIMINATE", "APPLICATION_REACTIVATE", "APPLICATION_WITHDRAW", "APPLICATION_PAUSE",
                "APPLICATION_RESUME", "APPLICATION_CASE_READ", "APPLICATION_CASE_CREATE", "APPLICATION_CASE_DECISION",
                "APPLICATION_CORRECT", "APPLICATION_METRIC_ADJUST");
        var approved = mainApproval();
        var combined = new java.util.ArrayList<>(actions);
        combined.addAll(List.of("OPENING_REASSIGN_DISPOSITION", "INTERVIEW_RESULT", "UNKNOWN", "FLOW_EDIT"));
        approved.setActions(combined);
        approved.setManagerEmployeeIds(List.of(HR));
        approved.setInterviewerEmployeeIds(List.of(HR));
        String path = "/recruiting/choices?companyId=" + company + "&purpose=";
        var choices = success(perform(MANAGER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path + "R04")));
        assertEquals(json.valueToTree(actions.stream().sorted().toList()), choices.required("grantableActions"));
        assertEquals(json.valueToTree(List.of("CONTACT")), choices.required("grantableFields"));
        var panel = success(perform(MANAGER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path + "R09")));
        assertEquals(2, panel.required("grantableActions").size());
        assertTrue(panel.required("grantableFields").isEmpty());
        denied(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path + "R04")));
        var request = grant(company, "expanded");
        request.put("actions", actions);
        var saved = success(send(MANAGER, "grant", request));
        assertEquals(saved, success(send(MANAGER, "grant", request)));
        var grants = context(HR).required(0).required("assignments");
        assertEquals(json.valueToTree(List.of("OPENING_READ")), grants.required(0).required("actions"));
        assertEquals(39, grants.required(1).required("actions").size());
        assertTrue(String.join(",", actions).length() > 320);
        for (var invalid : List.of(List.of("UNKNOWN"), List.of("APPLICATION_PAUSE", "APPLICATION_PAUSE"),
                List.of("OPENING_REASSIGN_DISPOSITION"), List.of("FLOW_EDIT"), combined)) {
            var fail = grant(company, "invalid-action");
            fail.put("actions", invalid);
            assertNotEquals(0, send(MANAGER, "grant", fail).required("code").asInt());
        }
        for (String role : List.of("R03", "R09")) {
            var fail = grant(company, "invalid-role");
            fail.put("roleCode", role);
            fail.put("fields", List.of());
            fail.put("actions", role.equals("R03") ? List.of("APPLICATION_PAUSE")
                    : List.of("INTERVIEW_RESULT", "OPENING_CLOSE"));
            denied(send(MANAGER, "grant", fail));
        }
        assertEquals(3, count("SELECT count(*) FROM t_recruiting_assignment"));
        assertEquals(3, count("SELECT count(*) FROM t_recruiting_receipt"));
        approved.setActions(List.of("OPENING_READ"));
        assertEquals(1, context(HR).required(0).required("assignments").size());
        denied(send(MANAGER, "grant", request));
    }

    @Test
    void writeScopeLocksCurrentActorAndAllApprovedOwners() throws Exception {
        long company = initialize().required("companyId").asLong();
        var access = bean(OpeningAccess.class);
        try {
            StaffTestIdentity.login(HR, false, null);
            new TransactionTemplate(bean(PlatformTransactionManager.class)).executeWithoutResult(status -> {
                assertTrue(access.lockForWrite(company, List.of(WEST, EAST), List.of(BACKUP, MANAGER, HR)));
                assertFalse(access.lockForWrite(company, List.of(WEST, NORTH), List.of(HR)));
                assertFalse(access.lockForWrite(company, List.of(WEST), List.of(SECOND_MANAGER)));
                assertFalse(access.lockForWrite(company, WEST, BACKUP, HR));
                assertTrue(access.grants(company, HR).isEmpty());
            });
        } finally {
            StaffTestIdentity.clear();
        }
    }

    @Test
    void initializationAuditKeepsOnlyResultCode() throws Exception {
        String base = "SELECT count(*) FROM t_operate_log WHERE operate_user_id=41001 "
                + "AND url='/recruiting/initialize' AND param IS NULL AND jsonb_typeof(response::jsonb)='object' "
                + "AND (response::jsonb - 'code')='{}'::jsonb AND response::jsonb->>'code' IS NOT NULL ";
        String ok = base + "AND success_flag";
        String refused = base + "AND NOT success_flag";
        long beforeOk = count(ok), beforeRefused = count(refused);
        success(send(ADMIN, "initialize", initial("audit")));
        assertNotEquals(0, send(ADMIN, "initialize", initial("duplicate")).required("code").asInt());
        for (int i = 0; i < 100 && (count(ok) <= beforeOk || count(refused) <= beforeRefused); i++) {
            Thread.sleep(30);
        }
        assertTrue(count(ok) > beforeOk);
        assertTrue(count(refused) > beforeRefused);
    }

    @Test
    void initializeOnce() throws Exception {
        var body = initial("start");
        var invalid = initial("invalid");
        invalid.put("adminEmployeeId", ADMIN);
        assertNotEquals(0, send(ADMIN, "initialize", invalid).required("code").asInt());
        denied(send(WILDCARD, "initialize", body));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_company"));
        var replies = concurrently(() -> send(ADMIN, "initialize", body), () -> send(ADMIN, "initialize", body));
        JsonNode original = success(replies.get(0));
        assertEquals(original, success(replies.get(1)));
        assertEquals(1, original.required("version").asInt());
        var changed = initial("start");
        changed.put("companyName", "Changed");
        assertNotEquals(0, send(ADMIN, "initialize", changed).required("code").asInt());
        // Another independent request must not create another appointment.
        assertNotEquals(0, send(ADMIN, "initialize", initial("new-request")).required("code").asInt());
        assertNotEquals(0, send(SECOND_ADMIN, "initialize", initial("another-request")).required("code").asInt());
        // The newly approved list is itself valid, but the original enterprise must remain unchanged.
        var approvals = bean(RecruitingApprovalProperties.class);
        var originalApprovals = approvals.getApprovals();
        try {
            approvals.setApprovals(List.of(approval("main", BACKUP, List.of(EAST, WEST), List.of(BACKUP, HR))));
            var changedOwner = initial("new-owner");
            changedOwner.put("adminEmployeeId", BACKUP);
            assertNotEquals(0, send(ADMIN, "initialize", changedOwner).required("code").asInt());
        } finally {
            approvals.setApprovals(originalApprovals);
        }
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt"));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_company"));
        assertEquals("Fixture main", db.queryForObject("SELECT company_name FROM t_recruiting_company", String.class));
        assertEquals(3, count("SELECT count(*) FROM t_recruiting_member"));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment"));
        assertEquals(MANAGER, db.queryForObject("SELECT employee_id FROM t_recruiting_assignment WHERE role_code='R02'", Long.class));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='start'"));
    }

    @Test
    void purposeBoundChoices() throws Exception {
        var initial = "/recruiting/choices?purpose=initialize&approvalRef=main";
        denied(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(initial)));
        assertEquals(MANAGER, success(perform(ADMIN, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(initial)))
                .required("people").get(0).required("id").asLong());
        long company = initialize().required("companyId").asLong();
        String path = "/recruiting/choices?purpose=R04&companyId=" + company;
        for (long actor : List.of(HR, WILDCARD, SECOND_MANAGER)) {
            denied(perform(actor, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path)));
        }
        var people = success(perform(MANAGER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path)))
                .required("people");
        assertEquals(List.of(HR, BACKUP), people.findValues("id").stream().map(JsonNode::asLong).toList());
        assertFalse(people.toString().contains("phone"));
    }

    @Test
    void contextAndScopedQueries() throws Exception {
        var main = initialize().required("companyId").asLong();
        var north = initializeNorth();
        var query = Map.of("companyId", main, "pageNum", 1, "pageSize", 10);
        for (long id : List.of(ADMIN, WILDCARD, HR)) {
            assertEquals(0, context(id).size());
            denied(send(id, "assignments", query));
        }
        denied(send(SECOND_MANAGER, "assignments", query));
        assertEquals(List.of(north), context(SECOND_MANAGER).findValues("companyId").stream()
                .map(JsonNode::asLong).distinct().toList());
        success(send(MANAGER, "grant", grant(main, "in-scope")));
        var page = success(send(MANAGER, "assignments", query));
        assertEquals(2, page.required("total").asInt());
        assertEquals(List.of(MANAGER, HR), page.required("list").findValues("employeeId").stream()
                .map(JsonNode::asLong).sorted().toList());
        var own = context(HR);
        assertEquals(1, own.size());
        assertEquals(main, own.get(0).required("companyId").asLong());
        assertEquals(1, own.get(0).required("departmentIds").size());
        assertEquals(WEST, own.get(0).required("departmentIds").get(0).asLong());
        var assignment = own.get(0).required("assignments").get(0);
        assertEquals("R04", assignment.required("roleCode").asText());
        assertEquals(WEST, assignment.required("departmentId").asLong());
        assertEquals("CONTACT", assignment.required("fields").get(0).asText());
        assertEquals("OPENING_READ", assignment.required("actions").get(0).asText());
    }

    @Test
    void grantChecksApproval() throws Exception {
        long company = initialize().required("companyId").asLong();
        for (var invalid : List.of(Map.entry("employeeId", MANAGER), Map.entry("employeeId", OTHER),
                Map.entry("departmentId", EAST), Map.entry("departmentId", NORTH),
                Map.entry("actions", List.of("OPENING_READ", "APPLICATION_READ")),
                Map.entry("fields", List.of("CONTACT", "SALARY")), Map.entry("approvalRef", "north"))) {
            var body = grant(company, "invalid-" + invalid.getKey());
            body.put(invalid.getKey(), invalid.getValue());
            assertNotEquals(0, send(MANAGER, "grant", body).required("code").asInt(), invalid.getKey());
        }
        var command = grant(company, "authorized");
        var extra = grant(company, "injected-role");
        extra.put("roleCode", "R02");
        assertNotEquals(0, send(MANAGER, "grant", extra).required("code").asInt());
        denied(send(ADMIN, "grant", command));
        denied(send(WILDCARD, "grant", command));
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=?", HR);
        assertNotEquals(0, send(MANAGER, "grant", command).required("code").asInt());
        db.update("UPDATE t_employee SET disabled_flag=false,deleted_flag=true WHERE employee_id=?", HR);
        assertNotEquals(0, send(MANAGER, "grant", command).required("code").asInt());
        db.update("UPDATE t_employee SET deleted_flag=false WHERE employee_id=?", HR);
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt"));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
        var result = success(send(MANAGER, "grant", command));
        assertEquals(result, success(send(MANAGER, "grant", command)));
        command.put("actions", List.of("OPENING_CREATE"));
        assertNotEquals(0, send(MANAGER, "grant", command).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
        assertEquals(2, count("SELECT count(*) FROM t_recruiting_receipt"));
    }

    @Test
    void grantReplayCannotChangeTarget() throws Exception {
        long company = initialize().required("companyId").asLong();
        var original = grant(company, "shared-id");
        var applied = success(send(MANAGER, "grant", original));
        var replacement = grant(company, "shared-id");
        replacement.put("employeeId", BACKUP);
        assertNotEquals(0, send(MANAGER, "grant", replacement).required("code").asInt());
        assertEquals(applied, success(send(MANAGER, "grant", original)));
        assertEquals(HR, db.queryForObject(
                "SELECT employee_id FROM t_recruiting_assignment WHERE role_code='R04'", Long.class));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='shared-id'"));
        // Both employees are approved. The changed target succeeds with an independent command.
        replacement.put("requestId", "backup-grant");
        success(send(MANAGER, "grant", replacement));
    }

    @Test
    void departmentFilterAppliesBeforePaginationAndCount() throws Exception {
        long company = initialize().required("companyId").asLong();
        success(send(MANAGER, "grant", grant(company, "hr-page")));
        var other = grant(company, "backup-page");
        other.put("employeeId", BACKUP);
        success(send(MANAGER, "grant", other));
        var people = new java.util.ArrayList<Long>();
        for (int page = 1; page <= 3; page++) {
            var result = success(send(MANAGER, "assignments", Map.of("companyId", company,
                    "departmentId", WEST, "pageNum", page, "pageSize", 1)));
            assertEquals(2, result.required("total").asInt());
            assertEquals(2, result.required("pages").asInt());
            var list = result.required("list");
            assertEquals(page == 3 ? 0 : 1, list.size());
            if (page < 3) {
                assertEquals(WEST, list.get(0).required("departmentId").asLong());
                people.add(list.get(0).required("employeeId").asLong());
            }
        }
        assertEquals(List.of(HR, BACKUP), people.stream().sorted().toList());
    }

    @Test
    void expirationRemovesAccessOnCurrentSession() throws Exception {
        long company = initialize().required("companyId").asLong();
        var expired = grant(company, "expired");
        expired.put("validUntil", Instant.now().minusSeconds(3600).toString());
        assertNotEquals(0, send(MANAGER, "grant", expired).required("code").asInt());
        var future = grant(company, "time-bound");
        future.put("validUntil", Instant.now().plusSeconds(3600).toString());
        var id = success(send(MANAGER, "grant", future)).required("assignmentId").asLong();
        var current = context(HR).get(0).required("assignments").get(0);
        assertEquals("ACTIVE", current.required("status").asText());
        assertFalse(current.required("validUntil").isNull());
        // Move the isolated fixture's deadline instead of sleeping for wall-clock expiry.
        assertEquals(1, db.update("""
                UPDATE t_recruiting_assignment SET valid_until=statement_timestamp()-interval '1 minute'
                WHERE assignment_id=?
                """, id));
        assertEquals(0, context(HR).size());
        var history = success(send(MANAGER, "assignments", Map.of("companyId", company,
                "departmentId", WEST, "pageNum", 1, "pageSize", 10)));
        assertEquals(1, history.required("total").asInt());
        assertEquals("EXPIRED", history.required("list").get(0).required("status").asText());
    }

    @Test
    void transferDoesNotCarryOldDepartmentGrant() throws Exception {
        long company = initialize().required("companyId").asLong();
        success(send(MANAGER, "grant", grant(company, "west")));
        assertEquals(1, context(HR).size());
        assertEquals(1, db.update("UPDATE t_employee SET department_id=? WHERE employee_id=?", EAST, HR));
        assertEquals(0, context(HR).size());
        assertNotEquals(0, send(MANAGER, "grant", grant(company, "old-scope")).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
    }

    @Test
    void revokeChecksBothCompanyAndTargetRole() throws Exception {
        long company = initialize().required("companyId").asLong();
        long north = initializeNorth();
        var issued = success(send(MANAGER, "grant", grant(company, "hr")));
        var revoke = revoke(issued, "manager-revoke");
        denied(send(SECOND_MANAGER, "revoke", revoke));
        denied(send(ADMIN, "revoke", revoke));
        var mismatched = revoke(issued, "wrong-company");
        mismatched.put("companyId", north);
        assertNotEquals(0, send(SECOND_MANAGER, "revoke", mismatched).required("code").asInt());
        assertEquals(1, context(HR).size());
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_assignment WHERE revoked_at IS NOT NULL"));
        assertEquals(3, count("SELECT count(*) FROM t_recruiting_receipt"));
        success(send(MANAGER, "revoke", revoke));
        assertEquals(0, context(HR).size());
    }

    @Test
    void assignmentAndReceiptRollBackTogether() throws Exception {
        var command = grant(initialize().required("companyId").asLong(), "rollback");
        var transaction = new TransactionTemplate(bean(PlatformTransactionManager.class));
        transaction.executeWithoutResult(tx -> {
            assertDoesNotThrow(() -> { success(send(MANAGER, "grant", command)); });
            tx.setRollbackOnly();
        });
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='rollback'"));
        success(send(MANAGER, "grant", command));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
    }

    @Test
    void revokeAndRegrant() throws Exception {
        var owner = initialize();
        var company = owner.required("companyId").asLong();
        var command = grant(company, "first");
        var original = success(send(MANAGER, "grant", command));
        assertEquals(1, context(HR).size());
        var stale = revoke(original, "stale");
        stale.put("expectedVersion", 2);
        assertNotEquals(0, send(MANAGER, "revoke", stale).required("code").asInt());
        assertEquals(1, context(HR).size());
        var revoke = revoke(original, "remove");
        var removed = success(send(MANAGER, "revoke", revoke));
        assertEquals(2, removed.required("version").asInt());
        assertEquals(0, context(HR).size());
        var replacement = success(send(MANAGER, "grant", grant(company, "second")));
        assertNotEquals(original.required("assignmentId"), replacement.required("assignmentId"));
        assertEquals(removed, success(send(MANAGER, "revoke", revoke)));
        assertEquals(1, context(HR).size());
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04' AND revoked_at IS NULL"));
        var revokeOwner = revoke(owner, "remove-manager");
        assertNotEquals(0, send(MANAGER, "revoke", revokeOwner).required("code").asInt());
        success(send(ADMIN, "revoke", revokeOwner));
        assertEquals(0, context(MANAGER).size());
        denied(send(MANAGER, "grant", command));
        denied(send(MANAGER, "revoke", revoke(replacement, "late")));
        assertEquals(1, context(HR).size());
    }

    @Test
    void managerRevokedBeforeGrantCannotIssueNewCommand() throws Exception {
        var owner = initialize();
        var pending = grant(owner.required("companyId").asLong(), "delayed-grant");
        assertEquals(1, context(MANAGER).size());
        success(send(ADMIN, "revoke", revoke(owner, "revoke-before-grant")));
        denied(send(MANAGER, "grant", pending));
        assertEquals(0, context(HR).size());
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='delayed-grant'"));
    }

    @Test
    void competingManagerRevocationAndGrantLeaveOnlyCommittedResults() throws Exception {
        var manager = initialize();
        var command = grant(manager.required("companyId").asLong(), "race-grant");
        var replies = concurrently(() -> send(ADMIN, "revoke", revoke(manager, "race-revoke")),
                () -> send(MANAGER, "grant", command));
        success(replies.get(0));
        var applied = replies.get(1).required("code").asInt() == 0;
        if (!applied) denied(replies.get(1));
        assertEquals(0, context(MANAGER).size());
        denied(send(MANAGER, "grant", command));
        assertEquals(applied ? 1 : 0, count("SELECT count(*) FROM t_recruiting_assignment WHERE role_code='R04'"));
        assertEquals(applied ? 1 : 0, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='race-grant'"));
    }
}
