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
            "APPLICATION_READ", "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE", "APPLICATION_ADVANCE",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");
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
                (43004,321),(43004,322),(43004,323),(43004,370),(43004,371),(43004,372),(43004,331),(43004,332),(43004,333),(43004,334),(43004,341),(43004,342)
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
        db.batchUpdate("DELETE FROM t_advance_receipt", "DELETE FROM t_application_reader",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_resume_asset", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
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

    @Test
    void markdownVersion() throws Exception {
        long first = success(register(HR, input("plain"))).required("applicationId").asLong();
        var next = input("formatted");
        next.put("bodyFormat", "MARKDOWN");
        next.put("resumeText", "## Experience");
        next.put("reuseApplicationId", first);
        long second = success(register(HR, next)).required("applicationId").asLong();
        assertEquals("PLAIN", success(detail(HR, first)).required("bodyFormat").asText());
        assertEquals("MARKDOWN", success(detail(HR, second)).required("bodyFormat").asText());
        next.put("bodyFormat", "PLAIN");
        assertNotEquals(0, register(HR, next).required("code").asInt());
    }

    private String syntheticPdf() throws Exception {
        var stream = new java.io.ByteArrayOutputStream();
        try (var pdf = new org.apache.pdfbox.pdmodel.PDDocument()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(stream);
        }
        return java.util.Base64.getEncoder().encodeToString(stream.toByteArray());
    }

    @Test
    void baselineCombinedMaterialKeepsPriorVersionAndReceipt() throws Exception {
        long prior = add("prior-text");
        String data = syntheticPdf();
        var file = success(submit(HR, "/application/upload",
                Map.of("name", "both.pdf", "openingId", opening, "pdf", data)));
        var form = input("baseline-both");
        form.put("reuseApplicationId", prior);
        form.put("bodyFormat", "MARKDOWN");
        form.put("resumeText", "## Experience");
        form.put("assetId", file.required("assetId").asText());
        var receipt = success(register(HR, form));
        assertEquals(receipt, success(register(HR, form)));
        long current = receipt.required("applicationId").asLong();
        var currentView = success(detail(HR, current));
        assertTrue(currentView.required("attached").asBoolean());
        assertEquals("MARKDOWN", currentView.required("bodyFormat").asText());
        assertEquals("## Experience", currentView.required("resumeText").asText());
        assertEquals(TEXT, success(detail(HR, prior)).required("resumeText").asText());
        assertEquals(data, success(perform(HR, get("/application/download/{id}", current))).asText());
        denied(perform(OTHER, get("/application/preview/{id}", current)));
        denied(perform(OTHER, get("/application/download/{id}", current)));
        assertEquals(1, count("SELECT count(*) FROM t_candidate"));
        assertEquals(2, count("SELECT count(*) FROM t_resume"));
        assertEquals(1, count("SELECT count(*) FROM t_resume WHERE resume_version=2 AND asset_id IS NOT NULL"));
    }

    @Test
    void privateOriginal() throws Exception {
        String data = syntheticPdf();
        var payload = Map.of("name", "example.pdf", "openingId", opening, "pdf", data);
        denied(submit(OTHER, "/application/upload", payload));
        assertNotEquals(0, submit(HR, "/application/upload", Map.of(
                "openingId", opening, "pdf", "YWJj", "name", "wrong.pdf")).required("code").asInt());
        var file = success(submit(HR, "/application/upload", payload));
        var form = input("original");
        form.remove("resumeText");
        form.put("assetId", file.required("assetId").asText());
        var receipt = success(register(HR, form));
        assertEquals(receipt, success(register(HR, form)));
        long id = receipt.required("applicationId").asLong();
        assertTrue(success(detail(HR, id)).required("attached").asBoolean());
        success(perform(HR, get("/application/preview/{id}", id)));
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        denied(perform(OTHER, get("/application/download/{id}", id)));
        db.update("DELETE FROM t_role_menu WHERE role_id=43004 AND menu_id=334");
        success(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
        db.update("INSERT INTO t_role_menu(role_id, menu_id) VALUES(43004,334)");
        db.update("DELETE FROM t_role_menu WHERE role_id=43004 AND menu_id=333");
        denied(perform(HR, get("/application/preview/{id}", id)));
        success(perform(HR, get("/application/download/{id}", id)));
        db.update("INSERT INTO t_role_menu(role_id, menu_id) VALUES(43004,333)");
        var expired = success(submit(HR, "/application/upload", payload));
        db.update("UPDATE t_resume_asset SET expires_at=now()-interval '1 minute'");
        var stale = input("stale-asset");
        stale.put("assetId", expired.required("assetId").asText());
        assertNotEquals(0, register(HR, stale).required("code").asInt());
        bean(org.openats.modules.candidate.service.ResumeExpiry.class).expire();
        assertEquals(1, count("SELECT count(*) FROM t_resume_asset"));
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        form.put("requestId", "again");
        assertNotEquals(0, register(HR, form).required("code").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE employee_id=?", HR);
        denied(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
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
        denied(advance(HR, move(second, "other-opening")));
        success(advance(HR, move(first, "first-opening")));
        assertEquals("SCREENING", success(detail(OTHER, second)).required("stage").asText());
    }

    @Test
    void confidentialOriginalScope() throws Exception {
        String data = syntheticPdf();
        var file = success(submit(HR, "/application/upload",
                Map.of("name", "restricted.pdf", "openingId", opening, "pdf", data)));
        var form = input("private-file");
        form.put("assetId", file.required("assetId").asText());
        long id = success(register(HR, form)).required("applicationId").asLong();
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        // Preview returns extracted text (the fixture has one blank page), never the PDF bytes.
        assertEquals(file.required("text").asText(), success(perform(HR, get("/application/preview/{id}", id))).asText());
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        var reduced = FULL.stream().filter(a -> !a.equals("OPENING_CONFIDENTIAL_READ")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), firstAssignment.required("assignmentId").asLong());
        denied(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
        denied(detail(HR, id));
        denied(register(HR, form));
    }

    @Test
    void intakeReplay() throws Exception {
        db.update("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=?", opening);
        var original = input("previous");
        assertNotEquals(0, register(HR, original).required("code").asInt());
        success(submit(HR, "/opening/resumeIntake", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Allow", "requestId", "allow")));
        var receipt = success(register(HR, original));
        var reader = assign(OTHER, FULL, true);
        long id = receipt.required("applicationId").asLong();
        allowReading(id, reader);
        success(detail(OTHER, id));
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 2,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        denied(detail(OTHER, id));
        denied(board(OTHER, "SCREENING", 1));
        success(submit(HR, "/opening/stopIntake", Map.of("openingId", opening, "expectedVersion", 3,
                "reason", "Pause", "requestId", "pause")));
        assertEquals(receipt, success(register(HR, original)));
        assertNotEquals(0, register(HR, input("new")).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_application"));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "revoke-original")));
        denied(register(HR, original));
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
        assertFalse(success(board(OTHER, "SCREENING", 1)).required("list").get(0).required("canAdvance").asBoolean());
        denied(advance(OTHER, move(id, "without-advance")));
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

    private JsonNode board(long actor, String stage, int number) throws Exception {
        return submit(actor, "/application/queryPage",
                Map.of("openingId", opening, "stage", stage, "pageNum", number, "pageSize", 1));
    }

    private Map<String, Object> move(long id, String key) {
        return new HashMap<>(Map.of("applicationId", id, "targetStage", "INTERVIEW",
                "expectedVersion", 1, "requestId", key, "reason", "Ready for interview"));
    }

    private JsonNode advance(long actor, Map<String, Object> command) throws Exception {
        return submit(actor, "/application/advance", command);
    }

    @Test
    void baselineSeparateOpeningAssignmentsCannotCombineAdvanceRights() throws Exception {
        long id = add("assignment-bound");
        var move = move(id, "bound-advance");
        var otherJob = success(submit(HR, "/opening/create", Map.of("companyId", company,
                "departmentId", WEST, "title", "Another", "location", "West", "ownerEmployeeId", HR,
                "seatCount", 1, "requestId", "another-opening"))).required("openingId").asLong();
        var second = grant(company, "second-scope");
        second.put("actions", List.of("OPENING_READ", "APPLICATION_ADVANCE"));
        long otherAssignment = success(send(MANAGER, "grant", second)).required("assignmentId").asLong();

        // Same actor, same company, different owning assignments. Only the combined set could advance.
        assertEquals(1, db.update("UPDATE t_opening SET owner_assignment_id=? WHERE opening_id=?",
                otherAssignment, otherJob));
        assertEquals(1, db.update("UPDATE t_opening_seat SET owner_assignment_id=? WHERE opening_id=?",
                otherAssignment, otherJob));
        long first = firstAssignment.required("assignmentId").asLong();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                "APPLICATION_READ,OPENING_READ", first));
        denied(advance(HR, move));
        assertEquals(0, count("SELECT count(*) FROM t_advance_receipt"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND stage='SCREENING'"));
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                "APPLICATION_ADVANCE,APPLICATION_READ,OPENING_READ", first));
        success(advance(HR, move));
        advancedOnce(id);
    }

    private void advancedOnce(long id) {
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE application_id=" + id));
        assertEquals(2, count("SELECT count(*) FROM t_stage_visit WHERE application_id=" + id));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND stage='INTERVIEW'"
                + " AND application_id=" + id));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE stage='INTERVIEW' AND version=2"
                + " AND application_id=" + id));
    }

    @Test
    void simultaneousAdvances() throws Exception {
        long id = add("concurrent");
        var one = move(id, "one");
        var two = move(id, "two");
        var results = concurrently(() -> advance(HR, one), () -> advance(HR, two));
        int winner = results.get(0).required("code").asInt() == 0 ? 0 : 1;
        var receipt = success(results.get(winner));
        assertEquals("INTERVIEW", receipt.required("stage").asText());
        assertEquals(2, receipt.required("version").asInt());
        assertNotEquals(0, results.get(1 - winner).required("code").asInt());
        var original = winner == 0 ? one : two;
        assertEquals(receipt, success(advance(HR, original)));
        original.put("reason", "Changed");
        assertNotEquals(0, advance(HR, original).required("code").asInt());
        var again = move(id, "again");
        again.put("expectedVersion", 2);
        assertNotEquals(0, advance(HR, again).required("code").asInt());
        assertEquals("SCREENING", success(register(HR, input("concurrent"))).required("stage").asText());
        advancedOnce(id);
    }

    @Test
    void legacyAdvanceReceiptStillReplaysAfterUpgrade() throws Exception {
        long id = add("legacy-receipt");
        var command = move(id, "old-request");
        var result = success(advance(HR, command));
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE digest_version=2 AND source_visit_id IS NOT NULL"));
        // Model the pre-upgrade row with its original field order, no visit identifiers and the original length framing.
        StringBuilder payload = new StringBuilder();
        for (String field : List.of("applicationId", "targetStage", "expectedVersion", "reason")) {
            var value = command.get(field).toString();
            payload.append(value.length()).append(':').append(value);
        }
        var bytes = payload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        assertEquals(1, db.update("""
                UPDATE t_advance_receipt SET digest_version=1,source_visit_id=NULL,result_visit_id=NULL,
                    target_stage=NULL,content_digest=? WHERE request_id='old-request'
                """, digest));
        assertEquals(result, success(advance(HR, command)));
        command.put("flowVersion", 1);
        command.put("visitId", result.required("visitId").asLong());
        assertNotEquals(0, advance(HR, command).required("code").asInt());
        advancedOnce(id);
    }

    @Test
    void retryRequiresCurrentAssignment() throws Exception {
        long id = add("retry");
        var command = move(id, "retry");
        var results = concurrently(() -> advance(HR, command), () -> advance(HR, command));
        assertEquals(success(results.get(0)), success(results.get(1)));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "revoked")));
        denied(advance(HR, command));
        denied(board(HR, "INTERVIEW", 1));
        advancedOnce(id);
    }

    @Test
    void boardFiltersAndOrdersBeforePaging() throws Exception {
        long first = add("first");
        long second = add("second");
        long third = add("third");
        db.update("UPDATE t_stage_visit SET entered_at=statement_timestamp() - interval '1 hour'");
        db.update("UPDATE t_stage_visit SET entered_at=statement_timestamp() WHERE application_id=?", first);
        int number = 0;
        for (long expected : List.of(first, third, second)) {
            var visible = success(board(HR, "SCREENING", ++number));
            assertEquals(3, visible.required("total").asInt());
            assertEquals(1, visible.required("list").size());
            var card = visible.required("list").get(0);
            assertEquals(expected, card.required("applicationId").asLong());
            assertTrue(card.required("canAdvance").asBoolean());
            assertTrue(card.hasNonNull("enteredAt"));
            noPrivateText(card);
        }
        assertEquals(0, success(board(HR, "INTERVIEW", 1)).required("total").asInt());
        success(advance(HR, move(first, "go")));
        assertEquals(2, success(board(HR, "SCREENING", 1)).required("total").asInt());
        var interview = success(board(HR, "INTERVIEW", 1));
        assertEquals(1, interview.required("total").asInt());
        assertFalse(interview.required("list").get(0).required("canAdvance").asBoolean());
    }

    private void allowReading(long id, JsonNode assignment) {
        db.update("""
                INSERT INTO t_application_reader(company_id,application_id,assignment_id,owner_assignment_id)
                VALUES (?,?,?,?)
                """, company, id, assignment.required("assignmentId").asLong(),
                firstAssignment.required("assignmentId").asLong());
    }

    @Test
    void readerSeesOnlyOneSubmission() throws Exception {
        var reader = assign(OTHER, FULL, true);
        long first = add("visible");
        var form = input("hidden");
        form.put("reuseApplicationId", first);
        long hidden = success(register(HR, form)).required("applicationId").asLong();
        denied(board(OTHER, "SCREENING", 1));
        allowReading(first, reader);
        var visible = success(board(OTHER, "SCREENING", 1));
        assertEquals(1, visible.required("total").asInt());
        var card = visible.required("list").get(0);
        assertEquals(first, card.required("applicationId").asLong());
        assertFalse(card.required("canAdvance").asBoolean());
        assertEquals(0, success(board(OTHER, "SCREENING", 2)).required("list").size());
        var resumes = success(page(OTHER, opening));
        assertEquals(1, resumes.required("total").asInt());
        assertEquals(first, resumes.required("list").get(0).required("applicationId").asLong());
        noPrivateText(success(detail(OTHER, first)));
        denied(detail(OTHER, hidden));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(advance(OTHER, move(first, "forbidden")));
        form.put("requestId", "reader-reuse");
        denied(register(OTHER, form));
        success(advance(HR, move(hidden, "move-hidden")));
        assertEquals(0, success(board(OTHER, "INTERVIEW", 1)).required("total").asInt());
        assertEquals(1, success(board(OTHER, "SCREENING", 1)).required("total").asInt());
        success(send(MANAGER, "revoke", revoke(reader, "end-reader")));
        denied(board(OTHER, "SCREENING", 1));
        denied(detail(OTHER, first));
    }

    @Test
    void readerWithoutResumeAccessLosesBoardAfterOwnerRevocation() throws Exception {
        var reader = assign(OTHER, List.of("OPENING_READ", "APPLICATION_READ"), false);
        long id = add("reader");
        allowReading(id, reader);
        assertEquals(1, success(board(OTHER, "SCREENING", 1)).required("total").asInt());
        denied(detail(OTHER, id));
        denied(page(OTHER, opening));
        denied(advance(OTHER, move(id, "reader")));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "end-owner")));
        denied(board(OTHER, "SCREENING", 1));
    }

    @Test
    void invalidAdvanceAndVisitFailure() throws Exception {
        long id = add("failure");
        var command = move(id, "failed");
        for (var change : List.of(Map.entry("targetStage", "HIRED"), Map.entry("expectedVersion", 2),
                Map.entry("reason", "x".repeat(201)))) {
            var invalid = new HashMap<>(command);
            invalid.put(change.getKey(), change.getValue());
            assertNotEquals(0, advance(HR, invalid).required("code").asInt());
        }
        denied(advance(ADMIN, command));
        db.execute("ALTER TABLE t_stage_visit ADD CONSTRAINT fixture_interview CHECK (stage <> 'INTERVIEW')");
        try {
            assertNotEquals(0, advance(HR, command).required("code").asInt());
            assertCounts(1, 1);
            assertEquals(0, count("SELECT count(*) FROM t_advance_receipt"));
            assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND next_stage IS NULL"));
            assertEquals(1, count("SELECT count(*) FROM t_application WHERE version=1 AND stage='SCREENING'"));
        } finally {
            db.execute("ALTER TABLE t_stage_visit DROP CONSTRAINT fixture_interview");
        }
        success(advance(HR, command));
        advancedOnce(id);
    }

    @Test
    void historyUsesVisitTimes() throws Exception {
        long id = add("dates");
        success(advance(HR, move(id, "next")));
        var visits = success(detail(HR, id)).required("history");
        assertEquals(2, visits.size());
        var initial = visits.get(0);
        var interview = visits.get(1);
        assertEquals("SCREENING", initial.required("stage").asText());
        assertEquals("INTERVIEW", initial.required("nextStage").asText());
        assertEquals("SCREENING", interview.required("previousStage").asText());
        assertEquals("INTERVIEW", interview.required("stage").asText());
        assertEquals(initial.required("exitedAt"), interview.required("enteredAt"));
        assertTrue(initial.hasNonNull("exitRecordedAt"));
        assertFalse(interview.hasNonNull("exitRecordedAt"));
        var reader = assign(OTHER, FULL, true);
        allowReading(id, reader);
        var limited = success(detail(OTHER, id)).required("history").required(0);
        assertFalse(limited.hasNonNull("exitRecordedAt"));
        assertFalse(limited.hasNonNull("reason"));
        assertFalse(interview.hasNonNull("exitedAt"));
        assertEquals(1, interview.required("flowVersion").asInt());
        assertNotEquals(initial.required("visitId"), interview.required("visitId"));
        // China local 10:00 on the fourth to 10:00 on the fifth, independent of date-only application.
        db.update("UPDATE t_application SET accepted_at='2025-01-04 10:00:00+08' WHERE application_id=?", id);
        db.update("""
                UPDATE t_stage_visit SET entered_at='2025-01-04 10:00:00+08', exited_at='2025-01-05 10:00:00+08'
                WHERE application_id=? AND stage='SCREENING'
                """, id);
        db.update("""
                UPDATE t_stage_visit SET entered_at='2025-01-05 10:00:00+08'
                WHERE application_id=? AND stage='INTERVIEW'
                """, id);
        var detail = success(detail(HR, id));
        assertEquals("2025-01-02", detail.required("appliedDate").asText());
        assertFalse(detail.hasNonNull("appliedAt"));
        assertEquals(86400, detail.required("history").get(0).required("durationSeconds").asLong());
        assertTrue(detail.required("history").get(1).required("durationSeconds").asLong() > 86400);
    }

    @Test
    void auditExcludesResumeAndContactOnWriteReadAndRefusal() throws Exception {
        var markers = new String[]{PHONE, CONTACT, "Private résumé", "Fixture Candidate", "confirmed-audit"};
        success(audited(HR, get("/opening/detail/{id}", opening), null, markers));
        var request = post("/application/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(input("audit")));
        long id = success(audited(HR, request, null, markers)).required("applicationId").asLong();
        var view = success(audited(HR, get("/application/detail/{id}", id), null, markers));
        assertEquals(TEXT, view.required("resumeText").asText());
        var refusal = audited(OTHER, get("/application/detail/{id}", id), null, markers);
        denied(refusal);
        noPrivateText(refusal);
        assertEquals(refusal, detail(OTHER, Long.MAX_VALUE));
        assertEquals(perform(OTHER, get("/opening/detail/{id}", opening)),
                perform(OTHER, get("/opening/detail/{id}", Long.MAX_VALUE)));
    }
}
