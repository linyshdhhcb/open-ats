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

class ApplicationCasePostgresTest extends RecruitingPostgresFixture {
    private static final List<String> ACTIONS = List.of("OPENING_READ", "OPENING_CREATE", "OPENING_CONFIDENTIALITY",
            "OPENING_CONFIDENTIAL_READ", "APPLICATION_READ", "APPLICATION_REGISTER", "RESUME_READ",
            "APPLICATION_ADVANCE", "INTERVIEW_SCHEDULE", "APPLICATION_PAUSE", "APPLICATION_RESUME", "APPLICATION_WITHDRAW", "APPLICATION_CASE_READ",
            "APPLICATION_CASE_CREATE", "APPLICATION_CASE_DECISION", "APPLICATION_CORRECT", "APPLICATION_METRIC_ADJUST", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");
    private long company, source, target, applicant, sourceVersion, targetVersion;
    private JsonNode first, sourceGrant, targetGrant;
    private String original;

    @BeforeEach
    void prepare() throws Exception {
        db.update("""
                INSERT INTO t_role_menu(role_id,menu_id)
                SELECT 43001,menu_id FROM t_menu WHERE menu_id IN
                    (321,322,323,331,332,333,334,341,342,351,352,353,370,371,372,384,385,386,390,391,392,393,394)
                """);
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (43001,41003),(43001,41004),(43001,41008),(43001,41005)");
        startSession(OTHER);
        startSession(BACKUP);
        var main = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, WILDCARD));
        main.setManagerEmployeeIds(List.of(WILDCARD));
        var roles = new java.util.ArrayList<>(ACTIONS);
        roles.add("OPENING_REASSIGN");
        roles.add("INTERVIEW_RESULT");
        main.setInterviewerEmployeeIds(List.of(HR));
        main.setActions(roles);
        var north = approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER, BACKUP));
        north.setActions(ACTIONS);
        db.update("UPDATE t_employee SET department_id=? WHERE employee_id=?", NORTH, BACKUP);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(main, north));
        company = initialize().required("companyId").asLong();
        sourceGrant = assign(HR);
        targetGrant = assign(OTHER);
        source = job(HR, "Source");
        target = job(OTHER, "Destination");
        targetVersion = 1;
        original = upload(HR, source);
        first = success(call(HR, "register", Map.of("openingId", source, "requestId", "register", "name", "Applicant",
                "phone", "13911112222", "assetId", original, "sourceCode", "UNKNOWN", "intentConfirmed", true,
                "evidenceRef", "primary", "appliedDate", "2025-02-01", "precision", "DATE")));
        applicant = first.required("applicationId").asLong();
        sourceVersion = 1;
    }

    @AfterEach
    void cleanup() {
        db.update("DELETE FROM t_report_snapshot");
        db.batchUpdate("DELETE FROM t_application_case_event", "DELETE FROM t_application_case",
                "DELETE FROM t_advance_receipt", "DELETE FROM t_stage_pause", "DELETE FROM t_application_receipt",
                "DELETE FROM t_interview_receipt", "DELETE FROM t_interview_participation", "DELETE FROM t_interview",
                "DELETE FROM t_stage_visit", "DELETE FROM t_application", "DELETE FROM t_resume",
                "DELETE FROM t_resume_asset", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening");
    }

    private JsonNode assign(long actor) throws Exception {
        var request = grant(company, "grant-" + actor);
        request.put("actions", ACTIONS);
        request.put("employeeId", actor);
        return success(send(MANAGER, "grant", request));
    }

    private long job(long owner, String title) throws Exception {
        return success(postBody(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", title, "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "opening-" + owner))).required("openingId").asLong();
    }

    private JsonNode postBody(long actor, String path, Map<String, ?> body) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode call(long actor, String action, Map<String, ?> body) throws Exception {
        return postBody(actor, "/application/" + action, body);
    }

    private String upload(long actor, long job) throws Exception {
        var stream = new java.io.ByteArrayOutputStream();
        try (var pdf = new org.apache.pdfbox.pdmodel.PDDocument()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(stream);
        }
        var data = java.util.Base64.getEncoder().encodeToString(stream.toByteArray());
        return success(call(actor, "upload", Map.of("name", "fixture.pdf", "openingId", job, "pdf", data)))
                .required("assetId").asText();
    }

    private Map<String, Object> create(String key) {
        return new HashMap<>(Map.of("sourceApplicationId", applicant, "sourceVersion", sourceVersion,
                "targetOpeningId", target, "targetOpeningVersion", targetVersion, "caseType", "TRANSFER",
                "evidenceRef", "proposed", "requestId", key));
    }

    private Map<String, Object> decide(JsonNode row, String decision, String key) {
        boolean sourceSide = "REVOKE".equals(decision);
        return new HashMap<>(Map.of("openingId", sourceSide ? source : target, "side", sourceSide ? "SOURCE" : "TARGET",
                "caseId", row.required("caseId").asLong(), "expectedVersion", row.required("version").asLong(),
                "sourceVersion", sourceVersion, "targetOpeningVersion", targetVersion,
                "decision", decision, "requestId", key, "evidenceRef", "evidence-" + key));
    }

    private JsonNode verify(JsonNode row, String key) throws Exception {
        var body = decide(row, "VERIFY", key);
        body.putAll(Map.of("intentScope", "TARGET_APPLICATION", "intentDate", "2025-03-02", "precision", "DATE"));
        return success(call(OTHER, "caseDecision", body));
    }

    private Map<String, Object> accept(JsonNode row, String key) {
        var body = decide(row, "ACCEPT_NEW", key);
        body.put("material", Map.of("name", "Applicant", "email", "new@example.invalid",
                "bodyFormat", "MARKDOWN", "resumeText", "## Independent", "sourceCode", "UNKNOWN"));
        return body;
    }

    private static void rejected(JsonNode result) {
        assertNotEquals(0, result.required("code").asInt());
    }

    private JsonNode correction() throws Exception {
        var form = create("correction");
        form.put("caseType", "CORRECTION");
        form.put("correctionReason", "Original submission");
        var created = success(call(HR, "caseCreate", form));
        return verify(created, "proof");
    }

    private void authorizeLead() throws Exception {
        var manager = grant(company, "manager");
        manager.put("roleCode", "R03");
        manager.put("employeeId", WILDCARD);
        manager.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN"));
        success(send(MANAGER, "grant", manager));
    }

    private void move(long id, long owner, JsonNode current, int version) throws Exception {
        success(postBody(WILDCARD, "/opening/reassign", Map.of("openingId", id, "ownerEmployeeId", owner,
                "previousAssignmentId", current.required("assignmentId").asLong(), "expectedVersion", version,
                "reason", "Independent approval", "requestId", "handoff-" + id + "-" + version)));
    }

    private void handoff() throws Exception {
        authorizeLead();
        move(source, OTHER, sourceGrant, 1);
    }

    private Map<String, Object> previewForm(JsonNode row) {
        var body = decide(row, "CORRECT_NEW", "apply");
        body.remove("requestId");
        body.remove("evidenceRef");
        return body;
    }

    private Map<String, Object> confirmed(JsonNode row) throws Exception {
        var plan = success(call(OTHER, "correctionPreview", previewForm(row)));
        assertTrue(plan.required("blockers").isEmpty(), plan::toString);
        var body = accept(row, "apply");
        body.put("decision", "CORRECT_NEW");
        body.put("previewDigest", plan.required("previewDigest").asText());
        return body;
    }

    @Test
    void correctionPreviewAndMetrics() throws Exception {
        var row = correction();
        denied(call(OTHER, "correctionPreview", previewForm(row)));
        handoff();
        var form = confirmed(row);
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,315),(43001,317)");
        var filter=Map.of("company",company,"openings",List.of(source),"start","2025-02-01","end","2025-02-28");
        var report="/application/report/publish";
        assertEquals(1,success(postBody(OTHER,report,filter)).required("result").get("applications").asInt());
        var before = Instant.now();
        var result = success(call(OTHER, "correct", form));
        var versions=success(postBody(OTHER,report,filter)).required("history");
        assertEquals(0,versions.get(0).get("result").get("applications").asInt());
        assertEquals(1,versions.get(1).get("result").get("applications").asInt());
        assertEquals("CORRECTED", result.required("status").asText());
        assertEquals(result, success(call(OTHER, "correct", form)));
        var query = new HashMap<String, Object>(Map.of("openingId", target, "caseId", row.required("caseId").asLong()));
        denied(call(HR, "correctionMetrics", query));
        var metrics = success(call(OTHER, "correctionMetrics", query));
        assertEquals(-1, metrics.get(0).required("delta").asInt());
        assertEquals(1, metrics.get(1).required("delta").asInt());
        query.put("asOf", before.toString());
        var past = success(call(OTHER, "correctionMetrics", query));
        assertEquals(1, metrics.get(0).required("correctionCount").asInt());
        assertEquals(0, past.get(0).required("correctionCount").asInt());
        assertEquals(0, past.get(0).required("delta").asInt());
        assertEquals(0, past.get(1).required("delta").asInt());
    }

    @Test
    void correctionChainAndReplay() throws Exception {
        var transfer = verify(success(call(HR, "caseCreate", create("transfer"))), "consent");
        var b = success(call(OTHER, "caseDecision", accept(transfer, "accept"))).required("targetApplicationId").asLong();
        var row = correction();
        handoff();
        var form = previewForm(row);
        form.putAll(Map.of("decision", "CORRECT_EXISTING", "targetApplicationId", b, "targetVersion", 1));
        var preview = success(call(OTHER, "correctionPreview", form));
        form.putAll(Map.of("previewDigest", preview.required("previewDigest").asText(), "requestId", "reuse", "evidenceRef", "proof"));
        var corrected = success(call(OTHER, "correct", form));
        assertEquals(b, corrected.required("targetApplicationId").asLong());
        assertEquals(corrected, success(call(OTHER, "correct", form)));
        assertEquals(2, db.queryForObject("SELECT count(*) FROM t_application", Integer.class));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL", Integer.class));
        source = target;
        applicant = b;
        target = success(postBody(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Third", "location", "West", "ownerEmployeeId", HR, "seatCount", 1,
                "requestId", "third"))).required("openingId").asLong();
        var next = create("next");
        next.putAll(Map.of("caseType", "CORRECTION", "correctionReason", "Original application"));
        var c = success(call(OTHER, "caseCreate", next));
        move(source, HR, targetGrant, 1);
        var evidence = decide(c, "VERIFY", "third-proof");
        evidence.putAll(Map.of("intentScope", "TARGET_APPLICATION", "intentDate", "2025-03-02", "precision", "DATE"));
        var verified = success(call(HR, "caseDecision", evidence));
        var plan = success(call(HR, "correctionPreview", previewForm(verified)));
        var third = accept(verified, "third-confirm");
        third.putAll(Map.of("decision", "CORRECT_NEW", "previewDigest", plan.required("previewDigest").asText()));
        success(call(HR, "correct", third));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL", Integer.class));
        assertEquals(2, db.queryForObject("SELECT count(*) FROM t_application_case WHERE status='CORRECTED'", Integer.class));
    }

    private Map<String, Object> linkForm(JsonNode row, long existing, String key) throws Exception {
        var form = previewForm(row);
        form.putAll(Map.of("decision", "CORRECT_EXISTING", "targetApplicationId", existing, "targetVersion", 1));
        var plan = success(call(OTHER, "correctionPreview", form));
        assertTrue(plan.required("blockers").isEmpty());
        form.putAll(Map.of("requestId", key, "evidenceRef", key, "previewDigest", plan.required("previewDigest").asText()));
        return form;
    }

    @Test
    void oppositeCorrectionsCannotCycle() throws Exception {
        var transfer = verify(success(call(HR, "caseCreate", create("transfer"))), "consent");
        long b = success(call(OTHER, "caseDecision", accept(transfer, "accept"))).required("targetApplicationId").asLong();
        authorizeLead();
        long a = applicant, firstOpening = source, secondOpening = target;
        move(secondOpening, HR, targetGrant, 1);
        targetVersion = 2;
        var forward = create("forward");
        forward.putAll(Map.of("caseType", "CORRECTION", "correctionReason", "Wrong opening"));
        var firstCase = success(call(HR, "caseCreate", forward));
        targetVersion = 1;
        applicant = b;
        source = secondOpening;
        target = firstOpening;
        var backward = create("reverse");
        backward.putAll(Map.of("caseType", "CORRECTION", "correctionReason", "Check origin"));
        var secondCase = success(call(HR, "caseCreate", backward));
        move(firstOpening, OTHER, sourceGrant, 1);
        move(secondOpening, OTHER, sourceGrant, 2);
        targetVersion = 2;
        var reverse = linkForm(verify(secondCase, "v2"), a, "back");
        target = secondOpening;
        targetVersion = 3;
        var direct = linkForm(verify(firstCase, "v1"), b, "direct");
        var results = concurrently(() -> call(OTHER, "correct", direct), () -> call(OTHER, "correct", reverse));
        assertEquals(1, results.stream().filter(r -> r.required("code").asInt() == 0).count(), results::toString);
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_application_case WHERE status='CORRECTED'", Integer.class));
    }

    @Test
    void correctionEndsPauseAndRejectsStalePreview() throws Exception {
        var row = correction();
        handoff();
        var form = confirmed(row);
        var pause = new HashMap<String, Object>(Map.of("applicationId", applicant, "expectedVersion", 1,
                "visitId", first.required("visitId").asLong(), "flowVersion", 1, "requestId", "post-review",
                "reasonCode", "OTHER", "reasonNote", "Wait", "resumeCondition", "Call",
                "reviewDate", "2099-01-01", "handlerAssignmentId", targetGrant.required("assignmentId").asLong()));
        pause.put("dispositions", List.of());
        sourceVersion = success(call(OTHER, "pause", pause)).required("version").asLong();
        rejected(call(OTHER, "correct", form));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_application", Integer.class));
        var revised = confirmed(row);
        success(call(OTHER, "correct", revised));
        assertEquals("CORRECT", db.queryForObject("SELECT end_kind FROM t_stage_pause WHERE application_id=?", String.class, applicant));
        assertEquals("CORRECT", db.queryForObject("SELECT exit_action FROM t_stage_visit WHERE application_id=?", String.class, applicant));
    }

    @Test
    void appointmentAfterPreviewBlocksCorrection() throws Exception {
        var interviewer = grant(company, "reviewer");
        interviewer.put("roleCode", "R09");
        interviewer.put("employeeId", HR);
        interviewer.put("actions", List.of("INTERVIEW_RESULT"));
        interviewer.put("fields", List.of());
        success(send(MANAGER, "grant", interviewer));
        var row = correction();
        handoff();
        var moved = success(call(OTHER, "advance", Map.of("applicationId", applicant, "targetStage", "INTERVIEW",
                "flowVersion",first.required("flowVersion").asInt(),"visitId",first.required("visitId").asLong(),
                "expectedVersion", 1, "requestId", "advance", "reason", "Ready for interview")));
        sourceVersion = moved.required("version").asLong();
        var form = confirmed(row);
        success(postBody(OTHER, "/interview/schedule", Map.of("applicationId", applicant, "expectedVersion", sourceVersion,
                "flowVersion",moved.required("flowVersion").asInt(),"visitId",moved.required("visitId").asLong(),
                "requestId", "interview", "interviewerEmployeeId", HR, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West")));
        rejected(call(OTHER, "correct", form));
        var plan = success(call(OTHER, "correctionPreview", previewForm(row)));
        assertFalse(plan.required("blockers").isEmpty());
        assertEquals("INTERVIEW", plan.required("impacts").get(0).required("type").asText());
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_application", Integer.class));
    }

    @Test
    void correctionRaceAndDenial() throws Exception {
        var row = correction();
        handoff();
        var form = confirmed(row);
        var wrong = new HashMap<>(form);
        wrong.put("previewDigest", "0".repeat(64));
        rejected(call(OTHER, "correct", wrong));
        denied(call(HR, "correct", form));
        var other = new HashMap<>(form);
        other.put("requestId", "parallel");
        var results = concurrently(() -> call(OTHER, "correct", form), () -> call(OTHER, "correct", other));
        assertEquals(1, results.stream().filter(r -> r.required("code").asInt() == 0).count(), results::toString);
        assertEquals(2, db.queryForObject("SELECT count(*) FROM t_application", Integer.class));
    }

    @Test
    void transferAcrossOwners() throws Exception {
        var pauseForm = new HashMap<String, Object>(Map.of("applicationId", applicant, "expectedVersion", 1,
                "visitId", first.required("visitId").asLong(), "flowVersion", 1, "requestId", "pause",
                "reasonCode", "OTHER", "reasonNote", "Wait", "resumeCondition", "Call",
                "reviewDate", "2099-01-01", "handlerAssignmentId", sourceGrant.required("assignmentId").asLong()));
        pauseForm.put("dispositions", List.of());
        var pause = success(call(HR, "pause", pauseForm));
        sourceVersion = pause.required("version").asLong();
        var search = Map.of("sourceApplicationId", applicant, "sourceVersion", sourceVersion, "pageNum", 1, "pageSize", 10);
        denied(call(OTHER, "caseTargets", search));
        var options = success(call(HR, "caseTargets", search));
        assertEquals(1, options.required("total").asInt());
        assertEquals(target, options.required("list").required(0).required("openingId").asLong());
        var command = create("new");
        denied(call(OTHER, "caseCreate", command));
        var row = success(call(HR, "caseCreate", command));
        assertEquals(row, success(call(HR, "caseCreate", command)));
        rejected(call(HR, "caseCreate", create("duplicate")));
        var inbox = Map.of("openingId", target, "side", "TARGET", "pageNum", 1, "pageSize", 10);
        denied(call(HR, "casePage", inbox));
        assertEquals(1, success(call(OTHER, "casePage", inbox)).required("total").asInt());
        var request = Map.of("openingId", target, "side", "TARGET", "caseId", row.required("caseId").asLong());
        denied(call(HR, "caseDetail", request));
        var received = success(call(OTHER, "caseDetail", request));
        assertFalse(received.hasNonNull("sourceApplicationId"));
        assertFalse(received.toString().contains("Applicant"));
        assertFalse(received.toString().contains("13911112222"));
        denied(perform(OTHER, get("/application/download/{id}", applicant)));
        rejected(call(OTHER, "caseDecision", accept(row, "premature")));
        var verified = verify(row, "consent");
        var a = accept(verified, "first");
        var b = accept(verified, "second");
        denied(call(HR, "caseDecision", a));
        var results = concurrently(() -> call(OTHER, "caseDecision", a), () -> call(OTHER, "caseDecision", b));
        int winner = results.get(0).required("code").asInt() == 0 ? 0 : 1;
        var accepted = success(results.get(winner));
        rejected(results.get(1 - winner));
        assertEquals("ACCEPTED", accepted.required("status").asText());
        var acceptedBody = winner == 0 ? a : b;
        assertEquals(accepted, success(call(OTHER, "caseDecision", acceptedBody)));
        assertEquals(1, count("SELECT count(*) FROM t_candidate"));
        assertEquals(2, count("SELECT count(*) FROM t_resume"));
        assertEquals(2, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_pause WHERE ended_at IS NULL"));
        var detail = success(call(HR, "caseDetail", Map.of("openingId", source, "side", "SOURCE",
                "caseId", row.required("caseId").asLong())));
        assertFalse(detail.hasNonNull("targetApplicationId"));
        assertFalse(detail.hasNonNull("decidedBy"));
        assertEquals(1, detail.required("events").size());
        assertEquals("CREATE", detail.required("events").required(0).required("decision").asText());
        var receivedDecision = success(call(OTHER, "caseDetail", request));
        assertEquals(OTHER, receivedDecision.required("decidedBy").asLong());
        assertTrue(receivedDecision.hasNonNull("effectiveAt"));
        assertEquals(2, receivedDecision.required("events").size());
        var decisionEvent = receivedDecision.required("events").required(1);
        assertEquals("ACCEPT_NEW", decisionEvent.required("decision").asText());
        assertTrue(decisionEvent.hasNonNull("occurredAt"));
        assertTrue(decisionEvent.hasNonNull("recordedAt"));
        assertFalse(receivedDecision.toString().contains("evidenceRef"));
        assertFalse(receivedDecision.toString().contains("decidedAssignmentId"));
        var other = accepted.required("targetApplicationId").asLong();
        denied(perform(HR, get("/application/detail/{id}", other)));
        var independent = success(perform(OTHER, get("/application/detail/{id}", other)));
        assertEquals("## Independent", independent.required("resumeText").asText());
        assertEquals("2025-03-02", independent.required("appliedDate").asText());
        success(call(HR, "withdraw", Map.of("applicationId", applicant, "flowVersion", 1, "expectedVersion", sourceVersion,
                "visitId", first.required("visitId").asLong(), "requestId", "withdraw", "verifiedAt", Instant.now().toString(),
                "evidenceRef", "withdrawal")));
        assertEquals("SCREENING", db.queryForObject("SELECT stage FROM t_application WHERE application_id=?", String.class, other));
        success(send(MANAGER, "revoke", revoke(targetGrant, "revoke")));
        denied(call(OTHER, "caseDecision", acceptedBody));
    }

    @Test
    void sameSubmissionAndDenial() throws Exception {
        var bad = create("wrong");
        bad.put("targetOpeningId", source);
        denied(call(HR, "caseCreate", bad));
        bad.put("targetOpeningId", 99999999L);
        denied(call(HR, "caseCreate", bad));
        var denied = success(call(HR, "caseCreate", create("decline")));
        success(call(OTHER, "caseDecision", decide(denied, "REJECT", "declined")));
        assertEquals(1, count("SELECT count(*) FROM t_application"));
        var first = verify(success(call(HR, "caseCreate", create("one"))), "verify-one");
        var receipt = success(call(OTHER, "caseDecision", accept(first, "accept-first")));
        var next = verify(success(call(HR, "caseCreate", create("two"))), "verify-two");
        rejected(call(OTHER, "caseDecision", accept(next, "duplicate")));
        var link = decide(next, "ACCEPT_EXISTING", "link");
        link.put("targetApplicationId", applicant);
        link.put("targetVersion", 1);
        rejected(call(OTHER, "caseDecision", link));
        link.put("targetApplicationId", receipt.required("targetApplicationId").asLong());
        assertEquals(receipt.required("targetApplicationId"), success(call(OTHER, "caseDecision", link)).required("targetApplicationId"));
        assertEquals(2, count("SELECT count(*) FROM t_application"));
        var latest = verify(success(call(HR, "caseCreate", create("third"))), "verify-latest");
        var independent = accept(latest, "new-intent");
        independent.put("independent", true);
        success(call(OTHER, "caseDecision", independent));
        assertEquals(3, count("SELECT count(*) FROM t_resume"));
        assertEquals(3, count("SELECT count(*) FROM t_stage_visit"));
    }

    @Test
    void independentMaterials() throws Exception {
        var verified = verify(success(call(HR, "caseCreate", create("new"))), "verified");
        var accept = accept(verified, "material");
        accept.put("candidateId", 9999);
        rejected(call(OTHER, "caseDecision", accept));
        accept.remove("candidateId");
        accept.put("material", Map.of("name", "Someone else", "phone", "123", "resumeText", "Document",
                "bodyFormat", "PLAIN", "sourceCode", "UNKNOWN"));
        rejected(call(OTHER, "caseDecision", accept));
        accept.put("material", Map.of("name", "Applicant", "phone", "123", "assetId", original,
                "bodyFormat", "PLAIN", "sourceCode", "UNKNOWN"));
        rejected(call(OTHER, "caseDecision", accept));
        assertEquals(1, count("SELECT count(*) FROM t_resume"));
        String fresh = upload(OTHER, target);
        accept.put("material", Map.of("name", "Applicant", "phone", "123", "assetId", fresh,
                "bodyFormat", "PLAIN", "sourceCode", "UNKNOWN"));
        var expiry = bean(org.openats.modules.candidate.service.ResumeExpiry.class);
        var results = concurrently(() -> call(OTHER, "caseDecision", accept), () -> {
            expiry.expire();
            return first;
        });
        var result = success(results.get(0));
        db.update("UPDATE t_resume_asset SET expires_at=statement_timestamp()-interval '1 second'");
        expiry.expire();
        assertEquals(result, success(call(OTHER, "caseDecision", accept)));
        assertEquals(2, count("SELECT count(DISTINCT asset_id) FROM t_resume"));
        assertEquals(2, count("SELECT count(*) FROM t_resume_asset"));
    }

    @Test
    void expiredMaterialAndCleanupRace() throws Exception {
        var verified = verify(success(call(HR, "caseCreate", create("expired"))), "intent");
        String expired = upload(OTHER, target);
        db.update("UPDATE t_resume_asset SET expires_at=statement_timestamp()-interval '5 minutes' WHERE asset_id=?", expired);
        var accept = accept(verified, "expired-file");
        accept.put("material", Map.of("name", "Applicant", "phone", "123", "assetId", expired,
                "bodyFormat", "PLAIN", "sourceCode", "UNKNOWN"));
        var expiry = bean(org.openats.modules.candidate.service.ResumeExpiry.class);
        var results = concurrently(() -> call(OTHER, "caseDecision", accept), () -> {
            expiry.expire();
            return first;
        });
        rejected(results.get(0));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit"));
        assertEquals(1, count("SELECT count(*) FROM t_application"));
        assertEquals(1, count("SELECT count(*) FROM t_resume"));
        assertEquals(1, count("SELECT count(*) FROM t_application_case WHERE status='VERIFIED' AND target_application_id IS NULL"));
        assertEquals(2, count("SELECT count(*) FROM t_application_case_event"));
        assertEquals(original, db.queryForObject("SELECT asset_id FROM t_resume_asset", String.class));
    }

    @Test
    void foreignAndConfidentialDestinationsStayHidden() throws Exception {
        long foreign = initializeNorth();
        var command = grant(foreign, "north-grant");
        command.put("approvalRef", "north");
        command.put("departmentId", NORTH);
        command.put("actions", ACTIONS);
        command.put("employeeId", BACKUP);
        success(send(SECOND_MANAGER, "grant", command));
        var north = success(postBody(BACKUP, "/opening/create", Map.of("companyId", foreign, "departmentId", NORTH,
                "ownerEmployeeId", BACKUP, "title", "Foreign", "seatCount", 1, "location", "North", "requestId", "foreign")));
        var foreignRequest = create("foreign");
        foreignRequest.put("targetOpeningId", north.required("openingId").asLong());
        denied(call(HR, "caseCreate", foreignRequest));
        success(postBody(OTHER, "/opening/setConfidentiality", Map.of("openingId", target, "expectedVersion", 1,
                "confidential", true, "requestId", "private", "reason", "Restricted search")));
        var query = Map.of("sourceApplicationId", applicant, "sourceVersion", 1, "pageNum", 1, "pageSize", 10);
        assertEquals(0, success(call(HR, "caseTargets", query)).required("total").asInt());
        targetVersion = 2;
        denied(call(HR, "caseCreate", create("private")));
        assertEquals(0, count("SELECT count(*) FROM t_application_case"));
    }

    @Test
    void stoppedAndChangedTargetRequiresNewVerification() throws Exception {
        var verified = verify(success(call(HR, "caseCreate", create("new"))), "first");
        var stale = accept(verified, "stale");
        success(postBody(OTHER, "/opening/stopIntake", Map.of("openingId", target, "expectedVersion", 1,
                "requestId", "stop", "reason", "Hold")));
        rejected(call(OTHER, "caseDecision", stale));
        targetVersion = 2;
        rejected(call(OTHER, "caseDecision", accept(verified, "stopped")));
        success(postBody(OTHER, "/opening/resumeIntake", Map.of("openingId", target, "expectedVersion", 2,
                "requestId", "resume", "reason", "Ready")));
        targetVersion = 3;
        rejected(call(OTHER, "caseDecision", accept(verified, "changed")));
        var refreshed = verify(verified, "new-consent");
        success(call(OTHER, "caseDecision", accept(refreshed, "verified")));
        assertEquals(2, count("SELECT count(*) FROM t_application_case_event WHERE decision='VERIFY'"));
        assertEquals(2, count("SELECT count(*) FROM t_application"));
    }

    @Test
    void trustedSubmissionAndExpiration() throws Exception {
        var one = verify(success(call(HR, "caseCreate", create("first"))), "verified");
        db.update("UPDATE t_application_case SET source_system='fixture',submission_key='one'");
        success(call(OTHER, "caseDecision", accept(one, "first")));
        var two = verify(success(call(HR, "caseCreate", create("second"))), "other-verified");
        db.update("UPDATE t_application_case SET source_system='fixture',submission_key='one' WHERE status='VERIFIED'");
        var duplicate = accept(two, "duplicate");
        duplicate.put("independent", true);
        rejected(call(OTHER, "caseDecision", duplicate));
        var expire = decide(two, "EXPIRE", "expiry");
        rejected(call(OTHER, "caseDecision", expire));
        db.update("UPDATE t_application_case SET expires_at=statement_timestamp()-interval '1 second' WHERE status='VERIFIED'");
        assertEquals("EXPIRED", success(call(OTHER, "caseDecision", expire)).required("status").asText());
        assertEquals(2, count("SELECT count(*) FROM t_application"));
        assertEquals(2, count("SELECT count(*) FROM t_resume"));
    }

    @Test
    void revokeAndAcceptRace() throws Exception {
        var verified = verify(success(call(HR, "caseCreate", create("race"))), "intent");
        var results = concurrently(() -> call(OTHER, "caseDecision", accept(verified, "accept")),
                () -> call(HR, "caseDecision", decide(verified, "REVOKE", "revoke")));
        int winner = results.get(0).required("code").asInt() == 0 ? 0 : 1;
        success(results.get(winner));
        rejected(results.get(1 - winner));
        assertEquals(3, count("SELECT count(*) FROM t_application_case_event"));
        assertEquals(winner == 0 ? 2 : 1, count("SELECT count(*) FROM t_application"));
    }
}
