package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** T02. Same employee sessions across grant/revoke; JDBC reads are independent of the application pool. */
class RecruitingAccessPostgresTest extends ManagementPostgresFixture {
    private static final long ADMIN = 41001, MANAGER = 41002, HR = 41003, OTHER = 41004,
            WILDCARD = 41005, SECOND_ADMIN = 41006, SECOND_MANAGER = 41007, BACKUP = 41008;
    private static final long EAST = 42001, WEST = 42002, NORTH = 42003;
    private final ObjectMapper json = new ObjectMapper();
    private final Map<Long, String> sessions = new HashMap<>();

    @org.junit.jupiter.api.BeforeAll
    static void loadLocalRegions() throws Exception {
        // MockMvc does not run the servlet listener that normally loads this bundled database.
        var resource = RecruitingAccessPostgresTest.class.getResource("/ip2region.xdb");
        org.openats.common.util.IpAddressUtils.init(java.nio.file.Path.of(resource.toURI()).toString());
    }

    @BeforeEach
    void seed() {
        db.batchUpdate("""
                INSERT INTO t_department (department_id,department_name,sort)
                VALUES (42001,'East',1),(42002,'West',2),(42003,'North',3)
                """, """
                INSERT INTO t_employee (employee_id,login_name,login_pwd,actual_name,department_id,
                                        disabled_flag,deleted_flag,administrator_flag)
                SELECT id,'staff-'||id,'','Person '||id,dept,false,false,id IN (41001,41006)
                FROM (VALUES (41001,42001),(41002,42001),(41003,42002),(41004,42002),
                             (41005,42002),(41006,42003),(41007,42003),(41008,42002)) AS staff(id,dept)
                """, """
                INSERT INTO t_role (role_id,role_name,role_code)
                VALUES (43001,'Hiring','hiring'),(43002,'All actions','all-actions')
                """, """
                INSERT INTO t_menu (menu_id,menu_name,menu_type,parent_id,create_user_id,perms_type,api_perms)
                VALUES (44001,'All recruiting assignments',3,310,41001,1,'recruiting:assignment:*')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43001,311),(43001,312),(43001,313),(43002,44001)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43001,41002),(43001,41007),(43002,41005)
                """);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER)),
                approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, BACKUP))));
        for (long id : List.of(ADMIN, MANAGER, HR, WILDCARD, SECOND_ADMIN, SECOND_MANAGER)) {
            sessions.put(id, bean(StaffSessions.class).issue(id, LoginDeviceEnum.PC));
        }
    }

    private RecruitingApprovalProperties.Approval approval(String ref, long manager,
                                                            List<Long> departments, List<Long> members) {
        var approved = new RecruitingApprovalProperties.Approval();
        approved.setApprovalRef(ref);
        approved.setCompanyName("Fixture " + ref);
        approved.setAdminEmployeeId(manager);
        approved.setDepartmentIds(departments);
        approved.setMemberEmployeeIds(members);
        approved.setActions(List.of("OPENING_CREATE", "OPENING_READ"));
        approved.setFields(List.of("CONTACT"));
        return approved;
    }

    @AfterEach
    void clear() {
        sessions.values().forEach(token -> bean(StaffSessions.class).logout(token));
        sessions.clear();
        // ManagementPostgresFixture owns this class's private disposable cluster.
        db.batchUpdate("DELETE FROM t_recruiting_receipt", "DELETE FROM t_recruiting_assignment",
                "DELETE FROM t_recruiting_member", "DELETE FROM t_recruiting_department",
                "DELETE FROM t_recruiting_company", "DELETE FROM t_role_employee WHERE role_id IN (43001,43002)",
                "DELETE FROM t_role_menu WHERE role_id IN (43001,43002)", "DELETE FROM t_menu WHERE menu_id=44001",
                "DELETE FROM t_role WHERE role_id IN (43001,43002)",
                "DELETE FROM t_employee WHERE employee_id BETWEEN 41001 AND 41008",
                "DELETE FROM t_department WHERE department_id BETWEEN 42001 AND 42003");
    }

    private JsonNode perform(long actor, MockHttpServletRequestBuilder request) throws Exception {
        var result = mvc.perform(request.header("Authorization", "Bearer " + sessions.get(actor)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode send(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/recruiting/" + operation).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode success(JsonNode result) {
        assertEquals(0, result.required("code").asInt(), () -> result.path("msg").asText());
        return result.required("data");
    }

    private void denied(JsonNode result) {
        assertEquals(30005, result.required("code").asInt());
        assertTrue(result.path("data").isMissingNode() || result.path("data").isNull());
    }

    private JsonNode context(long actor) throws Exception {
        return success(perform(actor, get("/recruiting/context"))).required("companies");
    }

    private Map<String, Object> initial(String request) {
        return new HashMap<>(Map.of("requestId", request, "approvalRef", "main", "companyName", "Fixture main",
                "adminEmployeeId", MANAGER, "departmentIds", List.of(EAST, WEST)));
    }

    private JsonNode initialize() throws Exception {
        return success(send(ADMIN, "initialize", initial("initialize-main")));
    }

    private Map<String, Object> grant(long company, String request) {
        return new HashMap<>(Map.of("companyId", company, "employeeId", HR, "departmentId", WEST,
                "actions", List.of("OPENING_READ"), "fields", List.of("CONTACT"),
                "approvalRef", "main", "requestId", request));
    }

    private Map<String, Object> revoke(JsonNode assignment, String request) {
        return new HashMap<>(Map.of("requestId", request, "companyId", assignment.required("companyId").asLong(),
                "assignmentId", assignment.required("assignmentId").asLong(),
                "expectedVersion", assignment.required("version").asLong(), "reason", "Fixture transfer"));
    }

    private List<JsonNode> concurrently(Callable<JsonNode> first, Callable<JsonNode> second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CyclicBarrier(2);
        try {
            var a = pool.submit(() -> { start.await(10, TimeUnit.SECONDS); return first.call(); });
            var b = pool.submit(() -> { start.await(10, TimeUnit.SECONDS); return second.call(); });
            return List.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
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
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt"));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_company"));
        assertEquals("Fixture main", db.queryForObject("SELECT company_name FROM t_recruiting_company", String.class));
        assertEquals(3, count("SELECT count(*) FROM t_recruiting_member"));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_assignment"));
        assertEquals(MANAGER, db.queryForObject("SELECT employee_id FROM t_recruiting_assignment WHERE role_code='R02'", Long.class));
        assertEquals(1, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='start'"));
    }

    private int count(String sql) {
        return db.queryForObject(sql, Integer.class);
    }

    private long initializeNorth() throws Exception {
        return success(send(SECOND_ADMIN, "initialize", Map.of("requestId", "north-start",
                "approvalRef", "north", "companyName", "Fixture north",
                "adminEmployeeId", SECOND_MANAGER, "departmentIds", List.of(NORTH)))).required("companyId").asLong();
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
