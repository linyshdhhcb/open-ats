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

/** T04. Disposable companies and real staff sessions. No external ATS, files or mail. */
class ApplicationAccessPostgresTest extends RecruitingPostgresFixture {
    private static final String CONTACT = "applicant@example.invalid";
    private static final String PHONE = "00012345678";
    private static final String TEXT = "Private résumé " + CONTACT;
    private static final List<String> FULL = List.of("OPENING_CREATE", "OPENING_READ",
            "APPLICATION_READ", "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE");
    private long company;
    private long opening;
    private JsonNode firstAssignment;
    private JsonNode firstOpening;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43004,'Intake','intake')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43004,321),(43004,322),(43004,323),(43004,331),(43004,332)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43004,41003),(43004,41004),(43004,41008)
                """);
        startSession(OTHER);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP));
        approved.setManagerEmployeeIds(List.of(BACKUP));
        var actions = new java.util.ArrayList<>(FULL);
        actions.add("OPENING_REASSIGN");
        approved.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved));
        company = initialize().required("companyId").asLong();
        firstAssignment = assign(HR, FULL, true);
        firstOpening = create(HR);
        opening = firstOpening.required("openingId").asLong();
    }

    private JsonNode assign(long actor, List<String> actions, boolean contact) throws Exception {
        var input = grant(company, "access-" + actor);
        input.put("employeeId", actor);
        input.put("actions", actions);
        input.put("fields", contact ? List.of("CONTACT") : List.of());
        if (actor == BACKUP) input.put("roleCode", "R03");
        return success(send(MANAGER, "grant", input));
    }

    @AfterEach
    void cleanApplications() {
        db.batchUpdate("DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43004", "DELETE FROM t_role_menu WHERE role_id=43004",
                "DELETE FROM t_role WHERE role_id=43004");
    }

    private JsonNode submit(long actor, String path, Map<String, ?> input) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    private JsonNode create(long owner) throws Exception {
        return success(submit(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "create-" + owner)));
    }

    private Map<String, Object> input(String key) {
        var form = new HashMap<String, Object>(Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
                "phone", PHONE, "email", CONTACT, "resumeText", TEXT, "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "confirmed-" + key, "appliedDate", "2025-01-02"));
        form.put("precision", "DATE");
        return form;
    }

    private JsonNode register(long actor, Map<String, Object> input) throws Exception {
        return submit(actor, "/application/register", input);
    }

    private long add(String key) throws Exception {
        return success(register(HR, input(key))).required("applicationId").asLong();
    }

    private JsonNode detail(long actor, long application) throws Exception {
        return perform(actor, get("/application/detail/{id}", application));
    }

    private JsonNode page(long actor, long position) throws Exception {
        return submit(actor, "/application/resumes", Map.of("openingId", position, "pageNum", 1, "pageSize", 10));
    }

    private void noPrivateText(JsonNode response) {
        for (var field : List.of("email", "phone", "resumeText")) {
            assertFalse(response.hasNonNull(field), field);
        }
        assertFalse(response.toString().contains(CONTACT));
        assertFalse(response.toString().contains(PHONE));
        assertFalse(response.toString().contains("Private résumé"));
    }

    private void assertCounts(int people, int submissions) {
        assertEquals(people, count("SELECT count(*) FROM t_candidate"));
        assertEquals(submissions, count("SELECT count(*) FROM t_resume"));
        assertEquals(submissions, count("SELECT count(*) FROM t_application"));
        assertEquals(submissions, count("SELECT count(*) FROM t_stage_visit"));
        assertEquals(submissions, count("SELECT count(*) FROM t_application_receipt"));
        assertEquals(0, count("SELECT count(*) FROM t_application WHERE notify_flag"));
    }

    @Test
    void concurrentRegistration() throws Exception {
        var form = input("once");
        var replies = concurrently(() -> register(HR, form), () -> register(HR, form));
        var receipt = success(replies.get(0));
        assertEquals(receipt, success(replies.get(1)));
        assertEquals(receipt, success(register(HR, form)));
        assertEquals("SCREENING", receipt.required("stage").asText());
        noPrivateText(receipt);
        form.put("resumeText", "different");
        assertNotEquals(0, register(HR, form).required("code").asInt());
        assertCounts(1, 1);
        assertEquals(TEXT, db.queryForObject("SELECT resume_text FROM t_resume", String.class));
    }

    @Test
    void invalidInputLeavesNothing() throws Exception {
        for (var change : List.of(Map.entry("stage", "HIRED"), Map.entry("candidateId", 1),
                Map.entry("resumeId", 1), Map.entry("intentConfirmed", false), Map.entry("evidenceRef", ""),
                Map.entry("appliedAt", "2025-01-02T12:00:00Z"), Map.entry("appliedDate", "2999-01-01"),
                Map.entry("precision", "INSTANT"))) {
            var invalid = input("bad-" + change.getKey());
            invalid.put(change.getKey(), change.getValue());
            assertNotEquals(0, register(HR, invalid).required("code").asInt(), change.getKey());
        }
        var invalid = input("no-contact");
        invalid.remove("phone");
        invalid.remove("email");
        assertNotEquals(0, register(HR, invalid).required("code").asInt());
        denied(register(ADMIN, input("denied")));
        assertCounts(0, 0);
    }

    @Test
    void reuseAndIndependentSubmissions() throws Exception {
        long first = add("first");
        var second = input("new-version");
        second.put("reuseApplicationId", first);
        second.put("resumeText", "New material");
        second.put("sourceCode", "EVENT");
        second.put("email", "new@example.invalid");
        long next = success(register(HR, second)).required("applicationId").asLong();
        assertNotEquals(first, next);
        var original = success(detail(HR, first));
        assertEquals(TEXT, original.required("resumeText").asText());
        assertEquals(CONTACT, original.required("email").asText());
        assertEquals(PHONE, original.required("phone").asText());
        assertEquals(1, original.required("resumeVersion").asInt());
        var later = success(detail(HR, next));
        assertEquals("New material", later.required("resumeText").asText());
        assertEquals(2, later.required("resumeVersion").asInt());
        assertEquals("EVENT", later.required("sourceCode").asText());
        assertCounts(1, 2);
        var mismatch = input("different-person");
        mismatch.put("reuseApplicationId", first);
        mismatch.put("name", "Someone Else");
        assertNotEquals(0, register(HR, mismatch).required("code").asInt());
        add("same-contact-new-intent");
        assertCounts(2, 3);
    }


    @Test
    void oneCandidateTwoOpenings() throws Exception {
        assign(OTHER, FULL, true);
        long otherOpening = create(OTHER).required("openingId").asLong();
        long first = add("first");
        var reuse = input("reuse");
        reuse.put("reuseApplicationId", first);
        reuse.put("resumeText", "Other job only");
        long second = success(register(HR, reuse)).required("applicationId").asLong();
        // Model historical data in the isolated fixture. The API permits only same-opening reuse.
        assertEquals(1, db.update("UPDATE t_application SET opening_id=? WHERE application_id=?", otherOpening, second));
        denied(detail(HR, second));
        denied(detail(OTHER, first));
        denied(page(HR, otherOpening));
        denied(page(OTHER, opening));
        assertEquals(TEXT, success(detail(HR, first)).required("resumeText").asText());
        assertEquals("Other job only", success(detail(OTHER, second)).required("resumeText").asText());
        for (long actor : List.of(HR, OTHER)) {
            var visible = success(page(actor, actor == HR ? opening : otherOpening));
            assertEquals(1, visible.required("total").asInt());
            assertEquals(1, visible.required("list").size());
            var summary = visible.required("list").get(0);
            assertEquals(actor == HR ? first : second, summary.required("applicationId").asLong());
            noPrivateText(summary);
        }
        reuse.put("requestId", "cross");
        reuse.put("openingId", otherOpening);
        denied(register(OTHER, reuse));
        assertCounts(1, 2);
    }

    @Test
    void handoffRechecksReadAndReplay() throws Exception {
        var next = assign(OTHER, List.of("OPENING_READ", "APPLICATION_REGISTER", "APPLICATION_READ", "RESUME_READ"), false);
        assign(BACKUP, List.of("OPENING_READ", "OPENING_REASSIGN"), false);
        var form = input("before");
        long id = success(register(HR, form)).required("applicationId").asLong();
        success(submit(BACKUP, "/opening/reassign", Map.of("openingId", opening, "ownerEmployeeId", OTHER,
                "previousAssignmentId", firstAssignment.required("assignmentId").asLong(),
                "expectedVersion", firstOpening.required("version").asLong(), "reason", "Transfer", "requestId", "transfer")));
        denied(detail(HR, id));
        denied(page(HR, opening));
        denied(register(HR, form));
        var redacted = success(detail(OTHER, id));
        assertEquals(id, redacted.required("applicationId").asLong());
        noPrivateText(redacted);
        var reuse = input("without-reuse");
        reuse.put("reuseApplicationId", id);
        denied(register(OTHER, reuse));
        success(send(MANAGER, "revoke", revoke(next, "revoke-user")));
        denied(detail(OTHER, id));
        denied(register(OTHER, input("revoked")));
        assertCounts(1, 1);
    }

    @Test
    void sourceAndDatePrecision() throws Exception {
        long id = add("date-only");
        var data = success(detail(HR, id));
        assertEquals("2025-01-02", data.required("appliedDate").asText());
        assertEquals("DATE", data.required("precision").asText());
        assertFalse(data.hasNonNull("appliedAt"));
        assertTrue(data.hasNonNull("acceptedAt"));
        assertTrue(data.hasNonNull("createdAt"));
        assertEquals("HR_MANUAL", data.required("entryMode").asText());
        assertEquals("员工推荐", data.required("sourceName").asText());
        try {
            assertEquals(1, db.update("UPDATE t_application_source SET source_name=? WHERE source_code='REFERRAL'", "Fixture"));
            assertEquals("员工推荐", success(detail(HR, id)).required("sourceName").asText());
        } finally {
            db.update("UPDATE t_application_source SET source_name=? WHERE source_code='REFERRAL'", "员工推荐");
        }
        var instant = input("instant");
        instant.put("precision", "INSTANT");
        instant.put("appliedAt", "2025-01-01T16:45:00Z");
        instant.put("sourceCode", "UNKNOWN");
        var info = success(detail(HR, success(register(HR, instant)).required("applicationId").asLong()));
        assertEquals("未知", info.required("sourceName").asText());
        assertTrue(info.hasNonNull("appliedAt"));
        instant.put("requestId", "wrong-day");
        instant.put("appliedDate", "2025-01-01");
        assertNotEquals(0, register(HR, instant).required("code").asInt());
        assertCounts(2, 2);
    }

    @Test
    void stageFailureRollsBack() throws Exception {
        var form = input("retry");
        db.execute("ALTER TABLE t_stage_visit ADD CONSTRAINT fixture_stage CHECK (stage <> 'SCREENING')");
        try {
            assertNotEquals(0, register(HR, form).required("code").asInt());
            assertCounts(0, 0);
        } finally {
            db.execute("ALTER TABLE t_stage_visit DROP CONSTRAINT fixture_stage");
        }
        success(register(HR, form));
        assertCounts(1, 1);
    }
}
