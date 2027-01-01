package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** T02. Same employee sessions across grant/revoke; JDBC reads are independent of the application pool. */
abstract class RecruitingPostgresFixture extends ManagementPostgresFixture {
    protected static final long ADMIN = 41001, MANAGER = 41002, HR = 41003, OTHER = 41004,
            WILDCARD = 41005, SECOND_ADMIN = 41006, SECOND_MANAGER = 41007, BACKUP = 41008;
    protected static final long EAST = 42001, WEST = 42002, NORTH = 42003;
    protected final ObjectMapper json = new ObjectMapper();
    private final Map<Long, String> sessions = new HashMap<>();

    private static String baselineSql;

    /** Inspect the current synthetic fixture using an independent connection. */
    protected Map<String, Object> baseline(long company) {
        return db.queryForMap(baselineSql, company);
    }

    @org.junit.jupiter.api.BeforeAll
    static void loadBaseline() throws java.io.IOException {
        var resource = new org.springframework.core.io.ClassPathResource("current/recruiting-facts.sql");
        String sql = resource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        baselineSql = "SELECT * FROM (" + sql + ") AS baseline WHERE company_id=?";
    }

    protected void withRolledBackFixture(Runnable exercise) {
        var manager = new org.springframework.jdbc.datasource.DataSourceTransactionManager(db.getDataSource());
        new org.springframework.transaction.support.TransactionTemplate(manager).executeWithoutResult(status -> {
            status.setRollbackOnly();
            exercise.run();
        });
    }

    @org.junit.jupiter.api.BeforeAll
    static void loadLocalRegions() throws Exception {
        // MockMvc does not run the servlet listener that normally loads this bundled database.
        var resource = RecruitingPostgresFixture.class.getResource("/ip2region.xdb");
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
            startSession(id);
        }
    }

    protected final RecruitingApprovalProperties.Approval approval(String ref, long manager,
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

    protected final void startSession(long id) {
        sessions.put(id, bean(StaffSessions.class).issue(id, LoginDeviceEnum.PC));
    }

    @AfterEach
    void clear() {
        sessions.values().forEach(token -> bean(StaffSessions.class).logout(token));
        sessions.clear();
        // ManagementPostgresFixture owns this class's private disposable cluster.
        db.batchUpdate("DELETE FROM t_advance_receipt", "DELETE FROM t_flow_revision",
                "DELETE FROM t_recruiting_receipt", "DELETE FROM t_recruiting_assignment",
                "DELETE FROM t_recruiting_member", "DELETE FROM t_recruiting_department",
                "DELETE FROM t_recruiting_company", "DELETE FROM t_role_employee WHERE role_id IN (43001,43002)",
                "DELETE FROM t_role_menu WHERE role_id IN (43001,43002)", "DELETE FROM t_menu WHERE menu_id=44001",
                "DELETE FROM t_role WHERE role_id IN (43001,43002)",
                "DELETE FROM t_employee WHERE employee_id BETWEEN 41001 AND 41008",
                "DELETE FROM t_department WHERE department_id BETWEEN 42001 AND 42003");
    }

    protected final JsonNode perform(long actor, MockHttpServletRequestBuilder request) throws Exception {
        return json.readTree(performRaw(actor,request).getContentAsByteArray());
    }

    protected final org.springframework.mock.web.MockHttpServletResponse performRaw(
            long actor, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + sessions.get(actor)))
                .andExpect(status().isOk()).andReturn().getResponse();
    }

    protected final JsonNode send(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/recruiting/" + operation).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    protected final JsonNode success(JsonNode result) {
        assertEquals(0, result.required("code").asInt(), () -> result.path("msg").asText());
        return result.required("data");
    }

    protected final void denied(JsonNode result) {
        assertEquals(30005, result.required("code").asInt());
        assertTrue(result.path("data").isMissingNode() || result.path("data").isNull());
    }

    protected final JsonNode context(long actor) throws Exception {
        return success(perform(actor, get("/recruiting/context"))).required("companies");
    }

    protected final Map<String, Object> initial(String request) {
        return new HashMap<>(Map.of("requestId", request, "approvalRef", "main", "companyName", "Fixture main",
                "adminEmployeeId", MANAGER, "departmentIds", List.of(EAST, WEST)));
    }

    protected final JsonNode initialize() throws Exception {
        return success(send(ADMIN, "initialize", initial("initialize-main")));
    }

    protected final Map<String, Object> grant(long company, String request) {
        return new HashMap<>(Map.of("companyId", company, "employeeId", HR, "departmentId", WEST,
                "actions", List.of("OPENING_READ"), "fields", List.of("CONTACT"),
                "approvalRef", "main", "requestId", request));
    }

    protected final Map<String, Object> revoke(JsonNode assignment, String request) {
        return new HashMap<>(Map.of("requestId", request, "companyId", assignment.required("companyId").asLong(),
                "assignmentId", assignment.required("assignmentId").asLong(),
                "expectedVersion", assignment.required("version").asLong(), "reason", "Fixture transfer"));
    }

    protected final List<JsonNode> concurrently(Callable<JsonNode> first, Callable<JsonNode> second) throws Exception {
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

    protected final List<JsonNode> orderedWrites(Callable<JsonNode> winner, Callable<JsonNode> challenger) throws Exception {
        var manager = bean(DataSourceTransactionManager.class);
        var jdbc = new JdbcTemplate(java.util.Objects.requireNonNull(manager.getDataSource()));
        var worker = Executors.newSingleThreadExecutor();
        var tx = manager.getTransaction(new DefaultTransactionDefinition());
        try {
            Integer holder = jdbc.queryForObject("SELECT pg_backend_pid()",Integer.class);
            var first = winner.call();
            success(first);
            long start = System.nanoTime();
            var waiter = worker.submit(challenger);
            List<Integer> waiting;
            do {
                waiting = jdbc.queryForList("""
                        SELECT DISTINCT pid FROM pg_locks WHERE NOT granted AND ?=ANY(pg_blocking_pids(pid))
                        """,Integer.class,holder);
                if (!waiting.isEmpty()) break;
                assertFalse(waiter.isDone(),"Competing command completed before the first transaction committed");
                Thread.sleep(10);
            } while (System.nanoTime()-start < TimeUnit.SECONDS.toNanos(30));
            assertEquals(1,waiting.size(),"The second connection never waited on the first");
            assertNotEquals(holder,waiting.get(0));
            assertFalse(waiter.isDone());
            manager.commit(tx);
            var second = waiter.get(30,TimeUnit.SECONDS);
            assertEquals(0,db.queryForObject("SELECT cardinality(pg_blocking_pids(?))",Integer.class,waiting.get(0)));
            System.out.printf("Transaction lock observed, elapsed to completion %d ms, business codes %d / %d%n",
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start),first.path("code").asInt(),second.path("code").asInt());
            return List.of(first,second);
        } finally {
            if (!tx.isCompleted()) manager.rollback(tx);
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(30,TimeUnit.SECONDS));
        }
    }

    protected final int count(String sql) {
        return db.queryForObject(sql, Integer.class);
    }

    protected final long initializeNorth() throws Exception {
        return success(send(SECOND_ADMIN, "initialize", Map.of("requestId", "north-start",
                "approvalRef", "north", "companyName", "Fixture north",
                "adminEmployeeId", SECOND_MANAGER, "departmentIds", List.of(NORTH)))).required("companyId").asLong();
    }

    /** T10 A24. Match the specific asynchronous record, even when the same actor retries the same URI. */
    protected final JsonNode audited(long actor, MockHttpServletRequestBuilder request,
                                     String failureType, String... privateMarkers) throws Exception {
        var result = mvc.perform(request.header("Authorization", "Bearer " + sessions.get(actor)))
                .andExpect(status().isOk()).andReturn();
        var reply = json.readTree(result.getResponse().getContentAsByteArray());
        String trace = result.getResponse().getHeader("X-Audit-Id");
        assertNotNull(trace, "Missing audit correlation");
        assertEquals(java.util.UUID.fromString(trace).toString(), trace);
        var records = List.<String>of();
        for (int attempt = 0; attempt < 100; attempt++) {
            records = db.queryForList("""
                    SELECT row_to_json(entry)::text FROM t_operate_log entry
                    WHERE position(? in content)>0
                    """, String.class, "traceId=" + trace);
            if (!records.isEmpty()) break;
            Thread.sleep(30);
        }
        assertEquals(1, records.size(), "Expected one audit record for this invocation");
        String raw = records.get(0);
        assertFalse(raw.contains(sessions.get(actor)));
        for (var marker : privateMarkers) assertFalse(raw.contains(marker), "Sensitive data in audit");
        var entry = json.readTree(raw);
        assertEquals(actor, entry.required("operate_user_id").asLong());
        assertEquals(result.getRequest().getRequestURI(), entry.required("url").asText());
        assertFalse(entry.path("module").asText("").isBlank());
        assertFalse(entry.path("method").asText("").isBlank());
        assertTrue(entry.required("param").isNull());
        assertEquals(reply.required("code").asInt() == 0, entry.required("success_flag").asBoolean());
        if (failureType == null) {
            assertTrue(entry.required("fail_reason").isNull());
            var saved = json.readTree(entry.required("response").asText());
            assertEquals(1, saved.size());
            assertEquals(reply.required("code"), saved.required("code"));
        } else {
            assertNotEquals(0, reply.required("code").asInt());
            assertTrue(entry.required("response").isNull());
            assertTrue(entry.required("fail_reason").asText().matches(failureType));
        }
        return reply;
    }
}
