package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** A01/A02/A14/A29 on the real MVC chain, with committed state checked on an independent connection. */
class OpeningAccessPostgresTest extends RecruitingPostgresFixture {
    private static final long LEAD = BACKUP, EAST_HR = WILDCARD, NORTH_HR = 41009;
    private long main;
    private long north;
    private long originalAssignment;

    @BeforeEach
    void prepareOpenings() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_employee (employee_id,login_name,login_pwd,actual_name,department_id,
                                        disabled_flag,deleted_flag,administrator_flag)
                VALUES (41009,'staff-41009','','North HR',42003,false,false,false)
                """, """
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43003,'Opening','opening')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES (43003,321),(43003,322),(43003,323)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43003,41003),(43003,41004),(43003,41005),(43003,41008),(43003,41009)
                """);
        db.update("UPDATE t_employee SET department_id=? WHERE employee_id=?", EAST, EAST_HR);
        for (long employee : List.of(OTHER, LEAD, NORTH_HR)) startSession(employee);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, LEAD, EAST_HR));
        approved.setManagerEmployeeIds(List.of(LEAD));
        approved.setActions(List.of("OPENING_READ", "OPENING_CREATE", "OPENING_REASSIGN"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER, NORTH_HR))));
        main = initialize().required("companyId").asLong();
        north = initializeNorth();
        originalAssignment = assign(HR, WEST);
        assign(OTHER, WEST);
        assign(LEAD, WEST);
        assign(EAST_HR, EAST);
        assign(NORTH_HR, NORTH);
    }

    private long assign(long employee, long department) throws Exception {
        var command = grant(department == NORTH ? north : main, "assign-" + employee);
        command.put("employeeId", employee);
        command.put("departmentId", department);
        command.put("approvalRef", department == NORTH ? "north" : "main");
        command.put("actions", List.of("OPENING_CREATE", "OPENING_READ"));
        if (employee == LEAD) {
            command.put("roleCode", "R03");
            command.put("actions", List.of("OPENING_CREATE", "OPENING_READ", "OPENING_REASSIGN"));
        }
        return success(send(department == NORTH ? SECOND_MANAGER : MANAGER, "grant", command))
                .required("assignmentId").asLong();
    }

    @AfterEach
    void clearOpenings() {
        db.batchUpdate("DELETE FROM t_opening_receipt", "DELETE FROM t_opening_handoff",
                "DELETE FROM t_opening_seat", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43003", "DELETE FROM t_role_menu WHERE role_id=43003",
                "DELETE FROM t_role WHERE role_id=43003", "DELETE FROM t_employee WHERE employee_id=41009");
    }

    private Map<String, Object> create(long owner, String key) {
        long department = owner == NORTH_HR ? NORTH : owner == EAST_HR ? EAST : WEST;
        return new HashMap<>(Map.of("requestId", key, "companyId", department == NORTH ? north : main,
                "departmentId", department, "title", "Analyst", "location", "Fixture",
                "ownerEmployeeId", owner, "seatCount", 2, "targetDate", "2035-03-10"));
    }

    private JsonNode write(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/opening/" + operation).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode detail(long actor, long opening) throws Exception {
        return perform(actor, get("/opening/detail/{id}", opening));
    }

    private JsonNode page(long actor, int number) throws Exception {
        return success(write(actor, "queryPage", Map.of("pageNum", number, "pageSize", 1,
                "keyword", "Analyst", "companyId", main)));
    }

    @Test
    void managerDelegationNeedsNamedApprovalAndCorrectRole() throws Exception {
        int before = count("SELECT count(*) FROM t_recruiting_assignment");
        var command = grant(main, "reject-manager");
        command.put("employeeId", HR);
        command.put("roleCode", "R03");
        command.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN"));
        denied(send(MANAGER, "grant", command));
        command.put("roleCode", "R04");
        denied(send(MANAGER, "grant", command));
        assertEquals(before, count("SELECT count(*) FROM t_recruiting_assignment"));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='reject-manager'"));
    }

    @Test
    void creationChecksScope() throws Exception {
        denied(write(ADMIN, "create", create(HR, "admin")));
        denied(write(HR, "create", create(EAST_HR, "foreign-dept")));
        denied(write(HR, "create", create(NORTH_HR, "foreign-company")));
        var bad = create(HR, "wrong-owner");
        bad.put("ownerEmployeeId", EAST_HR);
        denied(write(HR, "create", bad));
        for (int n : List.of(0, 101)) {
            var invalid = create(HR, "bad-count-" + n);
            invalid.put("seatCount", n);
            assertNotEquals(0, write(HR, "create", invalid).required("code").asInt());
        }
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=?", OTHER);
        denied(write(LEAD, "create", create(OTHER, "inactive")));
        assertEquals(0, count("SELECT count(*) FROM t_opening"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_seat"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_receipt"));
    }

    @Test
    void repeatedCreationIsAtomic() throws Exception {
        var body = create(HR, "same");
        var results = concurrently(() -> write(HR, "create", body), () -> write(HR, "create", body));
        var receipt = success(results.get(0));
        assertEquals(receipt, success(results.get(1)));
        assertEquals(receipt, success(write(HR, "create", body)));
        body.put("seatCount", 3);
        assertNotEquals(0, write(HR, "create", body).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_opening"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_receipt"));
        var value = success(detail(HR, receipt.required("openingId").asLong()));
        assertEquals(2, value.required("seatCount").asInt());
        assertEquals(2, value.required("availableCount").asInt());
        assertEquals("2035-03-10", value.required("targetDate").asText());
        var seats = value.required("seats");
        assertEquals(2, seats.size());
        assertEquals(2, receipt.required("seatIds").size());
        assertNotEquals(seats.get(0).required("seatId"), seats.get(1).required("seatId"));
        for (var seat : seats) {
            assertEquals("STANDARD", seat.required("seatType").asText());
            assertEquals("OPEN", seat.required("status").asText());
            assertEquals("2035-03-10", seat.required("targetDate").asText());
            assertTrue(seat.required("openedAt").isTextual());
            assertEquals(value.required("openedAt"), seat.required("openedAt"));
            assertEquals(HR, seat.required("ownerEmployeeId").asLong());
            assertEquals(receipt.get("seatIds").get(seat.required("seatNo").asInt() - 1), seat.required("seatId"));
        }
    }

    @Test
    void secondSeatFailureRollsBack() throws Exception {
        var body = create(HR, "two-seats");
        // Inject a database failure on seat 2 only in this test's disposable PostgreSQL cluster.
        db.execute("ALTER TABLE t_opening_seat ADD CONSTRAINT fixture_second_seat CHECK (seat_no <> 2)");
        try {
            assertNotEquals(0, write(HR, "create", body).required("code").asInt());
            assertEquals(0, count("SELECT count(*) FROM t_opening"));
            assertEquals(0, count("SELECT count(*) FROM t_opening_seat"));
            assertEquals(0, count("SELECT count(*) FROM t_opening_receipt"));
        } finally {
            db.execute("ALTER TABLE t_opening_seat DROP CONSTRAINT fixture_second_seat");
        }
        success(write(HR, "create", body));
        assertEquals(1, count("SELECT count(*) FROM t_opening"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat"));
    }

    @Test
    void visibleRowsAndTotals() throws Exception {
        long own = success(write(HR, "create", create(HR, "one"))).required("openingId").asLong();
        long peer = success(write(OTHER, "create", create(OTHER, "two"))).required("openingId").asLong();
        long east = success(write(EAST_HR, "create", create(EAST_HR, "three"))).required("openingId").asLong();
        long foreign = success(write(NORTH_HR, "create", create(NORTH_HR, "four"))).required("openingId").asLong();
        denied(write(ADMIN, "queryPage", Map.of("pageNum", 1, "pageSize", 10, "companyId", main)));
        denied(write(HR, "queryPage", Map.of("pageNum", 1, "pageSize", 10, "companyId", north)));
        denied(detail(HR, peer));
        denied(detail(HR, foreign));
        denied(detail(LEAD, east));
        denied(detail(ADMIN, own));
        var visible = page(HR, 1);
        assertEquals(1, visible.required("total").asInt());
        assertEquals(own, visible.required("list").get(0).required("openingId").asLong());
        assertEquals(0, page(HR, 2).required("list").size());
        var seen = new java.util.HashSet<Long>();
        for (int n : List.of(1, 2)) {
            var page = page(LEAD, n);
            assertEquals(2, page.required("total").asInt());
            assertEquals(2, page.required("pages").asInt());
            assertEquals(1, page.required("list").size());
            seen.add(page.required("list").get(0).required("openingId").asLong());
        }
        assertEquals(java.util.Set.of(own, peer), seen);
        assertEquals(0, page(LEAD, 3).required("list").size());
    }

    @Test
    void handoffChangesBothOpeningAndSeats() throws Exception {
        var request = create(HR, "transfer-source");
        var receipt = success(write(HR, "create", request));
        long id = receipt.required("openingId").asLong();
        var before = success(detail(HR, id));
        assertEquals(originalAssignment, before.required("ownerAssignmentId").asLong());
        var transfer = new HashMap<String, Object>(Map.of("openingId", id, "ownerEmployeeId", OTHER,
                "previousAssignmentId", originalAssignment, "expectedVersion", receipt.required("version").asLong(),
                "reason", "Fixture reassignment", "requestId", "transfer"));
        denied(write(HR, "reassign", transfer));
        for (long target : List.of(LEAD, EAST_HR, NORTH_HR)) {
            var invalid = new HashMap<>(transfer);
            invalid.put("ownerEmployeeId", target);
            invalid.put("requestId", "reject-" + target);
            denied(write(LEAD, "reassign", invalid));
        }
        assertEquals(0, count("SELECT count(*) FROM t_opening_handoff"));
        var result = success(write(LEAD, "reassign", transfer));
        assertEquals(result, success(write(LEAD, "reassign", transfer)));
        assertEquals(receipt.required("version").asLong() + 1, result.required("version").asLong());
        var stale = new HashMap<>(transfer);
        stale.put("requestId", "stale");
        stale.put("ownerEmployeeId", HR);
        assertNotEquals(0, write(LEAD, "reassign", stale).required("code").asInt());
        denied(detail(HR, id));
        assertEquals(0, page(HR, 1).required("total").asInt());
        assertEquals(1, page(OTHER, 1).required("total").asInt());
        var after = success(detail(OTHER, id));
        assertEquals(OTHER, after.required("ownerEmployeeId").asLong());
        assertNotEquals(originalAssignment, after.required("ownerAssignmentId").asLong());
        assertEquals(before.required("openedAt"), after.required("openedAt"));
        assertEquals(before.required("seats").findValues("openedAt"), after.required("seats").findValues("openedAt"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat WHERE owner_employee_id=41004"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_handoff"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_opening_handoff
                WHERE previous_employee_id=41003 AND new_employee_id=41004 AND changed_by=41008
                """));
    }
}
