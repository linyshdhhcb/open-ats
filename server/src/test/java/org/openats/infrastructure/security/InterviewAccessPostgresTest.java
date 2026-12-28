package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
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

/** T06. Real staff sessions with a disposable company and a second scope. */
class InterviewAccessPostgresTest extends RecruitingPostgresFixture {
    private static final List<String> OWNER = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
    private static final String ACTUAL = "2025-11-02T05:40:00Z";
    private static final String NOTE = "Private interviewer conclusion";
    private long company;
    private long opening;
    private long application;
    private JsonNode interviewer;
    private JsonNode owner;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43006,'Intake','intake')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43006,370),(43006,321),(43006,322),(43006,323),(43006,331),(43006,332),(43006,341),(43006,342),
                (43006,351),(43006,352),(43006,353)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43006,41003),(43006,41004),(43006,41008)
                """);
        startSession(OTHER);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP));
        approved.setInterviewerEmployeeIds(List.of(HR, OTHER, BACKUP));
        var actions = new java.util.ArrayList<>(OWNER);
        actions.add("INTERVIEW_RESULT");
        approved.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER))));
        company = initialize().required("companyId").asLong();
        var assignment = grant(company, "owner");
        assignment.put("actions", OWNER);
        assignment.put("fields", List.of());
        owner = success(send(MANAGER, "grant", assignment));
        interviewer = grantInterviewer(OTHER, false);
        grantInterviewer(BACKUP, true);
        opening = create(HR).required("openingId").asLong();
        application = candidate("intake");
    }

    private JsonNode grantInterviewer(long employee, boolean attendance) throws Exception {
        var assignment = grant(company, "interviewer-" + employee);
        assignment.put("roleCode", "R09");
        assignment.put("employeeId", employee);
        assignment.put("fields", List.of());
        assignment.put("actions", attendance ? List.of("INTERVIEW_RESULT", "INTERVIEW_ATTENDANCE")
                : List.of("INTERVIEW_RESULT"));
        return success(send(MANAGER, "grant", assignment));
    }

    @AfterEach
    void cleanInterviews() {
        db.batchUpdate("DELETE FROM t_interview_receipt", "DELETE FROM t_interview_evaluation",
                "DELETE FROM t_interview_participation", "DELETE FROM t_interview", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43006", "DELETE FROM t_role_menu WHERE role_id=43006",
                "DELETE FROM t_role WHERE role_id=43006");
    }

    private JsonNode submit(long actor, String path, Map<String, ?> input) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    private JsonNode create(long owner) throws Exception {
        return success(submit(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "create-" + owner)));
    }

    private long candidate(String key) throws Exception {
        var form = Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
                "email", "private@example.invalid", "resumeText", "Confidential", "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "intent", "appliedDate", "2025-01-02", "precision", "DATE");
        long id = success(submit(HR, "/application/register", form)).required("applicationId").asLong();
        success(submit(HR, "/application/advance", Map.of("applicationId", id, "requestId", key,
                "expectedVersion", 1, "targetStage", "INTERVIEW")));
        return id;
    }

    @Test
    void baselineRejectsMissingOrAmbiguousInterviewVisit() throws Exception {
        success(schedule(plan(OTHER)));
        assertEquals(1L, baseline(company).get("interviews"));
        assertEquals(0L, baseline(company).get("mapping_errors"));
        withRolledBackFixture(() -> {
            assertEquals(1, db.update("""
                    INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,exited_at,entered_by)
                    SELECT company_id,application_id,stage,entered_at,entered_at,entered_by
                    FROM t_stage_visit WHERE application_id=? AND stage='INTERVIEW'
                    """, application));
            assertEquals(1L, baseline(company).get("interview_errors"));
            assertEquals(2, db.update("""
                    UPDATE t_stage_visit SET stage='SCREENING' WHERE application_id=? AND stage='INTERVIEW'
                    """, application));
            assertEquals(1L, baseline(company).get("interview_errors"));
            assertEquals(1L, baseline(company).get("flow_errors"));
        });
        assertEquals(0L, baseline(company).get("mapping_errors"));
    }

    private Map<String, Object> plan(long person) {
        return new HashMap<>(Map.of("applicationId", application, "expectedVersion", 2,
                "interviewerEmployeeId", person, "startLocal", "2025-11-02T01:30:00",
                "endLocal", "2025-11-02T01:45:00", "zoneId", "America/New_York",
                "startOffset", "-04:00", "endOffset", "-05:00", "location", "West", "requestId", "plan"));
    }

    @Test
    void booking() throws Exception {
        var booking = bean(org.openats.modules.application.api.Booking.class);
        long another = candidate("second-booking");
        for (long id : List.of(application,another)) {
            var form = plan(OTHER);
            form.put("applicationId",id);
            form.put("requestId","slots-"+id);
            form.put("startLocal","2038-03-01T10:00:00");
            form.put("endLocal","2038-03-01T11:00:00");
            form.remove("startOffset");
            form.remove("endOffset");
            form.put("alternatives",List.of("2038-03-02T10:00:00","2038-03-03T10:00:00"));
            success(schedule(form));
        }
        var one = booking.options(application);
        var two = booking.options(another);
        assertEquals(3,one.size());
        assertFalse(booking.choose(application,two.get(0).optionId(),null));
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var results = pool.<Boolean>invokeAll(List.of(
                () -> booking.choose(application,one.get(0).optionId(),null),
                () -> booking.choose(another,two.get(0).optionId(),null)));
            boolean won = results.get(0).get();
            assertNotEquals(won,results.get(1).get());
            var options = won ? two : one;
            long loser = won ? another : application;
            assertTrue(booking.choose(loser,options.get(1).optionId(),null));
            assertFalse(booking.choose(loser,options.get(0).optionId(),options.get(1).optionId()));
            assertTrue(booking.options(loser).get(1).selected());
            assertTrue(booking.choose(loser,options.get(2).optionId(),options.get(1).optionId()));
            assertTrue(booking.options(loser).get(2).selected());
        } finally {
            pool.shutdownNow();
        }
    }

    private JsonNode schedule(Map<String, Object> command) throws Exception {
        return submit(HR, "/interview/schedule", command);
    }

    private JsonNode result(long actor, Map<String, ?> command) throws Exception {
        return submit(actor, "/interview/result", command);
    }

    private Map<String, Object> attendance(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "attend",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", ACTUAL));
    }

    private Map<String, Object> evaluation(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "rate",
                "operation", "EVALUATION", "conclusion", NOTE));
    }

    private JsonNode page(long actor, long scope) throws Exception {
        return submit(actor, "/interview/queryPage", Map.of("companyId", scope, "pageNum", 1, "pageSize", 10));
    }

    private JsonNode row(long actor) throws Exception {
        var visible = success(page(actor, company));
        assertEquals(1, visible.required("total").asInt());
        assertEquals(1, visible.required("list").size());
        assertFalse(visible.toString().contains("private@example.invalid"));
        return visible.required("list").get(0);
    }

    private void rejected(JsonNode reply) {
        assertNotEquals(0, reply.required("code").asInt());
    }

    private void counts(int sessions, int evaluations, int receipts) {
        assertEquals(sessions, count("SELECT count(*) FROM t_interview"));
        assertEquals(sessions, count("SELECT count(*) FROM t_interview_participation"));
        assertEquals(evaluations, count("SELECT count(*) FROM t_interview_evaluation"));
        assertEquals(receipts, count("SELECT count(*) FROM t_interview_receipt"));
    }

    @Test
    void confidentialParticipantScope() throws Exception {
        var receipt = success(schedule(plan(OTHER)));
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        assertEquals(0, success(page(BACKUP, company)).required("total").asInt());
        assertEquals(receipt.required("participationId"), row(OTHER).required("participationId"));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(perform(OTHER, get("/application/detail/{id}", application)));
        denied(result(BACKUP, attendance(receipt)));
        var attended = success(result(HR, attendance(receipt)));
        success(result(OTHER, evaluation(attended)));
        counts(1, 1, 3);
    }

    @Test
    void scheduleAcrossOffsetChange() throws Exception {
        for (String key : List.of("startOffset", "endOffset")) {
            var ambiguous = plan(OTHER);
            ambiguous.remove(key);
            rejected(schedule(ambiguous));
        }
        var gap = plan(OTHER);
        gap.put("startLocal", "2025-03-09T02:30:00");
        gap.put("endLocal", "2025-03-09T03:45:00");
        gap.remove("startOffset");
        gap.remove("endOffset");
        rejected(schedule(gap));
        var invalid = plan(OTHER);
        invalid.put("startOffset", "+08:00");
        rejected(schedule(invalid));
        var stale = plan(OTHER);
        stale.put("expectedVersion", 1);
        rejected(schedule(stale));
        counts(0, 0, 0);
        success(schedule(plan(OTHER)));
        var view = row(OTHER);
        assertEquals("America/New_York", view.required("zoneId").asText());
        assertEquals("2025-11-02", view.required("localDate").asText());
        assertEquals(Instant.parse("2025-11-02T05:30:00Z"), Instant.parse(view.required("startsAt").asText()));
        assertEquals(Instant.parse("2025-11-02T06:45:00Z"), Instant.parse(view.required("endsAt").asText()));
        for (String bound : List.of("from", "to")) {
            var page = success(submit(OTHER, "/interview/queryPage", Map.of("companyId", company, "pageNum", 1,
                    "pageSize", 1, bound, "2025-11-02T05:30:00Z")));
            assertEquals(bound.equals("from") ? 1 : 0, page.required("total").asInt());
        }
    }

    @Test
    void legacyScheduleReceiptKeepsItsOriginalVisit() throws Exception {
        var form = plan(OTHER);
        var original = success(schedule(form));
        StringBuilder payload = new StringBuilder();
        for (String field : List.of("applicationId", "expectedVersion", "interviewerEmployeeId",
                "startLocal", "endLocal", "startOffset", "endOffset", "zoneId", "location")) {
            String value = form.get(field).toString();
            payload.append(value.length()).append(':').append(value);
        }
        var digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(payload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(1, db.update("UPDATE t_interview_receipt SET digest_version=1,content_digest=? WHERE command='SCHEDULE'",
                java.util.HexFormat.of().formatHex(digest)));
        assertEquals(original, success(schedule(form)));
        form.put("flowVersion", 1);
        form.put("visitId", db.queryForObject("SELECT visit_id FROM t_interview", Long.class));
        rejected(schedule(form));
        counts(1, 0, 1);
    }

    @Test
    void scheduleReplayAndConflicts() throws Exception {
        var form = plan(OTHER);
        var results = concurrently(() -> schedule(form), () -> schedule(form));
        assertEquals(success(results.get(0)), success(results.get(1)));
        var changed = plan(BACKUP);
        rejected(schedule(changed));
        changed.put("requestId", "second");
        rejected(schedule(changed));
        success(send(MANAGER, "revoke", revoke(owner, "stop-scheduling")));
        denied(schedule(form));
        counts(1, 0, 1);
    }

    @Test
    void independentRolesAndPrivateEvaluation() throws Exception {
        denied(submit(OTHER, "/interview/schedule", plan(OTHER)));
        rejected(schedule(plan(HR)));
        var scheduled = success(schedule(plan(OTHER)));
        assertEquals(0, success(page(BACKUP, company)).required("total").asInt());
        denied(page(OTHER, initializeNorth()));
        denied(perform(OTHER, get("/application/detail/{id}", application)));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(result(BACKUP, attendance(scheduled)));
        denied(result(OTHER, attendance(scheduled)));
        assertFalse(row(OTHER).required("canAttend").asBoolean());
        var record = attendance(scheduled);
        var zone = java.time.ZoneId.of("Asia/Shanghai");
        var yesterday = java.time.LocalDate.now(zone).minusDays(1);
        var actual = yesterday.atTime(10, 0).atZone(zone).toInstant();
        record.put("actualAt", actual.toString());
        var present = success(result(HR, record));
        var rate = evaluation(present);
        denied(result(HR, rate));
        denied(result(BACKUP, rate));
        assertTrue(row(OTHER).required("canEvaluate").asBoolean());
        var replies = concurrently(() -> result(OTHER, rate), () -> result(OTHER, rate));
        var saved = success(replies.get(0));
        assertEquals(saved, success(replies.get(1)));
        assertEquals(saved, success(result(OTHER, rate)));
        var view = row(OTHER);
        assertEquals(NOTE, view.required("conclusion").asText());
        assertEquals(actual, Instant.parse(view.required("actualAt").asText()));
        assertEquals(yesterday.plusDays(1),
                Instant.parse(view.required("evaluatedAt").asText()).atZone(zone).toLocalDate());
        var summary = row(HR);
        assertTrue(summary.required("evaluated").asBoolean());
        assertFalse(summary.hasNonNull("conclusion"));
        assertFalse(summary.toString().contains(NOTE));
        var duplicate = evaluation(saved);
        duplicate.put("requestId", "second-rating");
        rejected(result(OTHER, duplicate));
        success(send(MANAGER, "revoke", revoke(interviewer, "stop-evaluating")));
        denied(page(OTHER, company));
        denied(result(OTHER, rate));
        counts(1, 1, 3);
    }

    @Test
    void dualRoleNeedsSeparateAssignment() throws Exception {
        var invalid = grant(company, "invalid-role");
        invalid.put("roleCode", "R09");
        invalid.put("actions", List.of("INTERVIEW_RESULT"));
        rejected(send(MANAGER, "grant", invalid)); // CONTACT is never an interviewer field.
        invalid.put("fields", List.of());
        invalid.put("actions", List.of("INTERVIEW_RESULT", "OPENING_READ"));
        rejected(send(MANAGER, "grant", invalid));
        invalid.put("actions", List.of("INTERVIEW_ATTENDANCE"));
        rejected(send(MANAGER, "grant", invalid));
        invalid.put("actions", List.of("INTERVIEW_RESULT"));
        invalid.put("employeeId", MANAGER);
        invalid.put("departmentId", EAST);
        rejected(send(MANAGER, "grant", invalid));
        rejected(schedule(plan(HR)));
        var separate = grantInterviewer(HR, true);
        var planned = success(schedule(plan(HR)));
        var attended = success(result(HR, attendance(planned)));
        var rate = evaluation(attended);
        success(result(HR, rate));
        assertEquals(NOTE, row(HR).required("conclusion").asText());
        success(send(MANAGER, "revoke", revoke(separate, "keep-owner-only")));
        denied(result(HR, rate));
        assertFalse(row(HR).hasNonNull("conclusion"));
        counts(1, 1, 3);
    }

    @Test
    void pendingAndAbsentAreNotEvaluations() throws Exception {
        var planned = success(schedule(plan(BACKUP)));
        var pending = row(BACKUP);
        assertEquals("PENDING", pending.required("attendance").asText());
        assertFalse(pending.required("canEvaluate").asBoolean());
        rejected(result(BACKUP, evaluation(planned)));
        var command = attendance(planned);
        command.put("actualAt", "2999-01-01T00:00:00Z");
        rejected(result(BACKUP, command));
        command.put("attendance", "ABSENT");
        command.put("actualAt", ACTUAL);
        rejected(result(BACKUP, command));
        command.remove("actualAt");
        var absent = success(result(BACKUP, command));
        rejected(result(BACKUP, evaluation(absent)));
        var view = row(BACKUP);
        assertEquals("ABSENT", view.required("attendance").asText());
        assertFalse(view.hasNonNull("actualAt"));
        assertFalse(view.required("evaluated").asBoolean());
        assertFalse(view.hasNonNull("conclusion"));
        counts(1, 0, 2);
    }

    @Test
    void mixedCommandsAreAtomic() throws Exception {
        var planned = success(schedule(plan(BACKUP)));
        var command = attendance(planned);
        command.put("conclusion", NOTE);
        rejected(result(HR, command));
        command.put("conclusion", null);
        rejected(result(BACKUP, command));
        assertEquals("PENDING", row(BACKUP).required("attendance").asText());
        counts(1, 0, 1);
        var clean = attendance(planned);
        var replies = concurrently(() -> result(HR, clean), () -> result(BACKUP, clean));
        assertEquals(1, replies.stream().filter(reply -> reply.required("code").asInt() == 0).count());
        var present = row(BACKUP);
        assertEquals("PRESENT", present.required("attendance").asText());
        var invalid = evaluation(present);
        invalid.put("attendance", "ABSENT");
        rejected(result(BACKUP, invalid));
        invalid.remove("attendance");
        invalid.put("actualAt", null);
        rejected(result(BACKUP, invalid));
        counts(1, 0, 2);
    }

    @Test
    void receiptFailureRollsBack() throws Exception {
        db.execute("ALTER TABLE t_interview_receipt ADD CONSTRAINT fixture_no_plan CHECK (request_id <> 'plan')");
        try {
            rejected(schedule(plan(OTHER)));
            counts(0, 0, 0);
        } finally {
            db.execute("ALTER TABLE t_interview_receipt DROP CONSTRAINT fixture_no_plan");
        }
        success(schedule(plan(OTHER)));
        counts(1, 0, 1);
    }

    @Test
    void auditExcludesInterviewConclusionOnSubmissionAndReview() throws Exception {
        var scheduled = success(schedule(plan(OTHER)));
        var present = success(result(HR, attendance(scheduled)));
        var payload = json.writeValueAsBytes(evaluation(present));
        denied(audited(BACKUP, post("/interview/result").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, NOTE));
        success(audited(OTHER, post("/interview/result").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, NOTE));
        var view = success(audited(OTHER, post("/interview/queryPage").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("companyId", company, "pageNum", 1, "pageSize", 10))),
                null, NOTE));
        assertEquals(NOTE, view.required("list").get(0).required("conclusion").asText());
        assertFalse(row(HR).hasNonNull("conclusion"));
    }
}
