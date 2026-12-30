package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class FlowAccessPostgresTest extends RecruitingPostgresFixture {
    private static final String FLOW = "/application/flow/";
    private static final List<String> CONFIG = List.of("FLOW_READ", "FLOW_EDIT", "FLOW_PUBLISH", "FLOW_RETIRE");
    private static final List<String> BUSINESS = List.of("OPENING_CREATE", "OPENING_READ", "OPENING_BIND_FLOW",
            "APPLICATION_ELIMINATE", "APPLICATION_WITHDRAW", "APPLICATION_REACTIVATE", "APPLICATION_PAUSE", "APPLICATION_RESUME", "APPLICATION_RETURN_STAGE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "OFFER_ISSUE", "OFFER_RESPOND", "OFFER_RELEASE",
            "OFFER_ARRIVAL", "OFFER_READ", "OFFER_CREATE", "SALARY_WRITE", "RESUME_READ",
            "APPLICATION_REGISTER", "APPLICATION_READ", "APPLICATION_ADVANCE", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");
    private long company, north, initial, opening;
    private ObjectNode graph;
    private volatile boolean dynamicEnabled;

    @Override
    protected void registerTestBeans(org.springframework.beans.factory.config.ConfigurableListableBeanFactory beans) {
        beans.registerSingleton("dynamicIntake",
                (org.openats.modules.application.service.DynamicIntake) () -> dynamicEnabled);
    }

    @BeforeEach
    void prepareFlows() throws Exception {
        dynamicEnabled = true;
        db.update("""
                INSERT INTO t_role_menu(role_id,menu_id)
                SELECT 43001,menu_id FROM t_menu WHERE menu_id IN (321,322,323,331,332,341,342,351,352,353,361,362,363,364,365,366,367,368,369,371,372,376,377,378,379,380,381,382,383,384,385,386)
                """);
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (43001,41003),(43001,41004),(43001,41008)");
        startSession(OTHER);
        startSession(BACKUP);
        var main = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP));
        main.setManagerEmployeeIds(List.of(BACKUP));
        main.setConfigActions(CONFIG);
        var actions = new java.util.ArrayList<>(BUSINESS);
        actions.add("INTERVIEW_RESULT");
        actions.add("OPENING_REASSIGN");
        main.setActions(actions);
        main.setInterviewerEmployeeIds(List.of(OTHER));
        var second = approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER));
        second.setConfigActions(CONFIG);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(main, second));
        company = initialize().required("companyId").asLong();
        north = initializeNorth();
        var grant = grant(company, "assign-flow");
        grant.put("actions", BUSINESS);
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var first = success(call(MANAGER, FLOW + "queryPage", page(company))).required("list").required(0);
        assertEquals(1, first.required("flowVersion").asInt());
        assertEquals("PUBLISHED", first.required("status").asText());
        initial = first.required("flowRevisionId").asLong();
        graph = (ObjectNode) detail(initial).required("definition");
        opening = success(call(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "ownerEmployeeId", HR, "seatCount", 1, "title", "Analyst", "location", "West", "requestId", "job")))
                .required("openingId").asLong();
        assertEquals(initial, db.queryForObject("SELECT flow_revision_id FROM t_opening", Long.class));
    }

    @AfterEach
    void clearFlows() {
        db.update("DELETE FROM t_interview_waiver");
        db.update("DELETE FROM t_screen_round");
        bean(org.openats.modules.offer.config.OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_offer_action", "DELETE FROM t_onboarding", "DELETE FROM t_offer_response",
                "DELETE FROM t_offer_issue", "DELETE FROM t_seat_occupation", "DELETE FROM t_offer_content",
                "DELETE FROM t_offer", "DELETE FROM t_interview_receipt", "DELETE FROM t_interview_evaluation",
                "DELETE FROM t_interview_participation", "DELETE FROM t_interview", "DELETE FROM t_advance_receipt", "DELETE FROM t_stage_pause", "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit",
                "DELETE FROM t_application", "DELETE FROM t_resume", "DELETE FROM t_candidate",
                "DELETE FROM t_opening_receipt", "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period",
                "DELETE FROM t_opening");
    }

    private JsonNode call(long user, String path, Map<String, ?> body) throws Exception {
        return perform(user, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private Map<String, Object> page(long companyId) {
        return new HashMap<>(Map.of("companyId", companyId, "pageNum", 1, "pageSize", 20));
    }

    private JsonNode detail(long id) throws Exception {
        return success(call(MANAGER, FLOW + "detail", Map.of("companyId", company, "flowRevisionId", id)));
    }

    private Map<String, Object> draft(String key) {
        return new HashMap<>(Map.of("companyId", company, "name", "Hiring", "definition", graph,
                "sourceRevisionId", initial, "expectedVersion", 0, "requestId", key));
    }

    private Map<String, Object> decision(long id, long expected, String key) {
        return Map.of("companyId", company, "flowRevisionId", id, "expectedVersion", expected, "requestId", key);
    }

    private Map<String, Object> bind(long id, long expected, String key) {
        return Map.of("openingId", opening, "flowRevisionId", id, "expectedVersion", expected, "requestId", key);
    }

    private JsonNode register(String key) throws Exception {
        return call(HR, "/application/register", Map.of("openingId", opening, "requestId", key,
                "name", "Applicant", "email", "fixture@example.invalid", "resumeText", "Resume",
                "sourceCode", "REFERRAL", "intentConfirmed", true, "evidenceRef", "confirmed",
                "appliedDate", "2025-01-01", "precision", "DATE"));
    }

    private static void rejected(JsonNode response) {
        assertNotEquals(0, response.required("code").asInt());
    }

    private void publishCustom(boolean interviewRequired) throws Exception {
        dynamicEnabled = true;
        var nodes = graph.required("nodes");
        ((ObjectNode) nodes.required(0)).put("key", "CHECK");
        ((ObjectNode) nodes.required(1)).put("key", "MEET");
        var edges = graph.required("edges");
        ((ObjectNode) edges.required(0)).put("from", "CHECK").put("to", "MEET");
        ((ObjectNode) edges.required(1)).put("from", "MEET");
        if (interviewRequired) {
            ((ArrayNode) nodes.required(0).required("capabilities")).add("INTERVIEW");
            ((ArrayNode) edges.required(0).required("conditions")).add("INTERVIEW_COMPLETED");
        }
        long id = success(call(MANAGER, FLOW + "save", draft("new-flow"))).required("flowRevisionId").asLong();
        success(call(MANAGER, FLOW + "publish", decision(id, 1, "pub")));
        success(call(HR, "/opening/bindFlow", bind(id, 1, "bind")));
    }

    private Map<String, Object> command(JsonNode receipt, String key) {
        return new HashMap<>(Map.of("applicationId", receipt.required("applicationId").asLong(),
                "visitId", receipt.required("visitId").asLong(), "flowVersion", receipt.required("flowVersion").asInt(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", key));
    }

    private void recordIntent(String stage, long offer) throws Exception {
        var query = Map.of("openingId", opening, "stage", stage, "flowVersion", 2, "pageNum", 1, "pageSize", 10);
        var card = success(call(HR, "/application/queryPage", query)).required("list").required(0);
        var body = command(card, "intent");
        var preview = new HashMap<>(body);
        preview.remove("requestId");
        preview.put("action", "PAUSE");
        assertFalse(success(call(HR, "/application/actionPreview", preview)).required("allowed").asBoolean());
        preview.put("action", "WITHDRAW");
        assertTrue(success(call(HR, "/application/actionPreview", preview)).required("withdrawalPending").asBoolean());
        body.put("evidenceRef", "confirmed");
        body.put("verifiedAt", java.time.Instant.now().toString());
        var result = success(call(HR, "/application/withdraw", body));
        assertTrue(result.required("withdrawalPending").asBoolean());
        assertEquals(card.required("visitId"), result.required("visitId"));
        assertEquals(stage, result.required("stage").asText());
        assertEquals(result, success(call(HR, "/application/withdraw", body)));
        body.put("expectedVersion", result.required("version").asLong());
        body.put("requestId", "duplicate");
        rejected(call(HR, "/application/withdraw", body));
        var pending = success(call(HR, "/application/queryPage", query)).required("list").required(0);
        assertTrue(pending.required("withdrawalPending").asBoolean());
        var view = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/offer/detail/{id}", offer)));
        assertTrue(view.required("withdrawalPending").asBoolean());
        var capacity = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/opening/detail/{id}", opening)));
        assertEquals(1, capacity.required("pendingReleaseCount").asInt());
        assertEquals(0, capacity.required("waitingResponseCount").asInt());
        assertEquals(0, capacity.required("pendingArrivalCount").asInt());
        assertFalse(view.required("canConfirmArrival").asBoolean());
        assertEquals("OCCUPIED", db.queryForObject("SELECT status FROM t_opening_seat", String.class));
    }

    private Map<String, Object> pauseInput(long actor, JsonNode source, String request) throws Exception {
        var preview = command(source, request);
        preview.remove("requestId");
        preview.put("action", "PAUSE");
        var impact = success(call(actor, "/application/actionPreview", preview));
        assertTrue(impact.required("allowed").asBoolean(), impact.toString());
        assertEquals("OTHER", impact.required("reasons").required(0).required("code").asText());
        var input = command(source, request);
        input.put("handlerAssignmentId", impact.required("handlerAssignmentId").asLong());
        input.put("reasonCode", "OTHER");
        input.put("reasonNote", "Awaiting availability");
        input.put("resumeCondition", "Availability confirmed");
        input.put("reviewDate", java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString());
        input.put("dispositions", impact.required("dispositions"));
        return input;
    }

    private Map<String, Object> resumeInput(JsonNode paused, String request) {
        var body = command(paused, request);
        body.put("pauseId", paused.required("pauseId").asLong());
        body.put("evidenceRef", "confirmation-001");
        return body;
    }

    @Test
    void pauseAndResume() throws Exception {
        var first = success(register("first"));
        var next = success(register("second"));
        var input = pauseInput(HR, first, "pause-one");
        denied(call(OTHER, "/application/pause", input));
        var bad = new HashMap<>(input);
        bad.remove("reasonNote");
        rejected(call(HR, "/application/pause", bad));
        bad.put("reasonCode", "NOT_MATCH");
        rejected(call(HR, "/application/pause", bad));
        bad = new HashMap<>(input);
        bad.put("reviewDate", "2020-01-01");
        rejected(call(HR, "/application/pause", bad));
        bad = new HashMap<>(input);
        bad.put("handlerAssignmentId", 9999999);
        rejected(call(HR, "/application/pause", bad));
        var paused = success(call(HR, "/application/pause", input));
        assertEquals(paused, success(call(HR, "/application/pause", input)));
        assertEquals(first.required("visitId"), paused.required("visitId"));
        var q = Map.of("openingId", opening, "pageNum", 1, "pageSize", 10, "stage", "SCREENING", "paused", true);
        var page = success(call(HR, "/application/queryPage", q));
        assertEquals(1, page.required("total").asInt());
        var card = page.required("list").required(0);
        assertFalse(card.required("canAdvance").asBoolean());
        assertTrue(card.required("paused").asBoolean());
        assertEquals(paused.required("pauseId"), card.required("pauseId"));
        var move = command(paused, "advance-first");
        move.put("targetStage", "INTERVIEW");
        rejected(call(HR, "/application/advance", move));
        move = command(next, "advance-second");
        move.put("targetStage", "INTERVIEW");
        success(call(HR, "/application/advance", move));
        var resume = resumeInput(paused, "resume");
        denied(call(OTHER, "/application/resume", resume));
        var resumed = success(call(HR, "/application/resume", resume));
        assertEquals(3, resumed.required("version").asInt());
        assertEquals(first.required("visitId"), resumed.required("visitId"));
        var again = success(call(HR, "/application/pause", pauseInput(HR, resumed, "pause-again")));
        assertEquals(resumed, success(call(HR, "/application/resume", resume)));
        var wrong = resumeInput(again, "wrong-pause");
        wrong.put("pauseId", paused.required("pauseId").asLong());
        rejected(call(HR, "/application/resume", wrong));
        var withdraw = command(again, "withdraw-paused");
        withdraw.put("evidenceRef", "verified");
        withdraw.put("verifiedAt", java.time.Instant.now().toString());
        success(call(HR, "/application/withdraw", withdraw));
        assertEquals(1, count("SELECT count(*) FROM t_stage_pause p JOIN t_stage_visit v USING(visit_id) WHERE p.end_kind='WITHDRAW' AND p.ended_at=v.exited_at"));
        assertEquals(0, count("SELECT count(*) FROM t_stage_pause WHERE ended_at IS NULL"));
        var history = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/application/detail/{id}", first.required("applicationId").asLong()))).required("history").required(0);
        assertEquals(2, history.required("pauses").size());
        assertTrue(history.hasNonNull("exitRecordedAt"));
        for (var item : history.required("pauses")) {
            assertEquals(HR, item.required("endedBy").asLong());
            assertTrue(item.hasNonNull("endRecordedAt"));
            assertFalse(item.hasNonNull("endedAssignmentId"));
            assertFalse(item.hasNonNull("endEvidenceRef"));
        }
        var less = BUSINESS.stream().filter(s -> !s.equals("APPLICATION_RESUME") && !s.equals("APPLICATION_WITHDRAW")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE employee_id=? AND company_id=?",
                String.join(",", less), HR, company);
        var limited = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/application/detail/{id}", first.required("applicationId").asLong()))).required("history").required(0);
        for (var item : limited.required("pauses")) {
            assertFalse(item.hasNonNull("endedBy"));
            assertFalse(item.hasNonNull("endRecordedAt"));
        }
        assertEquals(history.required("durationSeconds").asLong(),
                history.required("netSeconds").asLong() + history.required("pausedSeconds").asLong());
    }

    @Test
    void pausedInterviewKeepsRealFactsAndRejectsStaleDecisions() throws Exception {
        var reviewer = grant(company, "reviewer");
        reviewer.put("roleCode", "R09");
        reviewer.put("employeeId", OTHER);
        reviewer.put("actions", List.of("INTERVIEW_RESULT"));
        reviewer.put("fields", List.of());
        success(send(MANAGER, "grant", reviewer));
        var move = command(success(register("applicant")), "advance");
        move.put("targetStage", "INTERVIEW");
        var current = success(call(HR, "/application/advance", move));
        var stale = pauseInput(HR, current, "pause");
        var plan = command(current, "schedule");
        plan.putAll(Map.of("interviewerEmployeeId", OTHER, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West"));
        var meeting = success(call(HR, "/interview/schedule", plan));
        rejected(call(HR, "/application/pause", stale));
        var stopped = success(call(HR, "/application/pause", pauseInput(HR, current, "pause")));
        var id = meeting.required("participationId").asLong();
        success(call(HR, "/interview/result", Map.of("participationId", id, "expectedVersion", 1, "requestId", "post-attend",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", "2025-01-01T02:15:00Z")));
        success(call(OTHER, "/interview/result", Map.of("participationId", id, "expectedVersion", 2,
                "requestId", "post-eval", "operation", "EVALUATION", "conclusion", "Approved")));
        success(call(HR, "/application/resume", resumeInput(stopped, "resume")));
    }

    @Test
    void oldDraftDoesNotSurvivePause() throws Exception {
        var rule = new org.openats.modules.offer.config.OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(WEST);
        rule.setVersion("v1");
        rule.setApprovalMode("EXEMPT");
        rule.setIssueEnabled(true);
        bean(org.openats.modules.offer.config.OfferProperties.class).setRules(List.of(rule));
        var move = command(success(register("applicant")), "advance");
        move.put("targetStage", "INTERVIEW");
        var current = success(call(HR, "/application/advance", move));
        var draft = command(current, "draft");
        draft.putAll(Map.of("amount", "1000.00", "currency", "EUR", "period", "YEAR",
                "seatId", db.queryForObject("SELECT seat_id FROM t_opening_seat", Long.class)));
        long offer = success(call(HR, "/offer/create", draft)).required("offerId").asLong();
        var issue = Map.of("offerId", offer, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "issue");
        var input = pauseInput(HR, current, "pause");
        var incomplete = new HashMap<>(input);
        incomplete.put("dispositions", List.of());
        rejected(call(HR, "/application/pause", incomplete));
        var stopped = success(call(HR, "/application/pause", input));
        rejected(call(HR, "/offer/issue", issue));
        draft.put("requestId", "new");
        draft.put("expectedVersion", stopped.required("version").asLong());
        rejected(call(HR, "/offer/create", draft));
        for (String capability : List.of("SCHEDULE", "DRAFT")) {
            var result = success(call(HR, "/application/queryPage", Map.of("openingId", opening,
                    "pageNum", 1, "pageSize", 10, "capability", capability)));
            assertEquals(0, result.required("total").asInt());
        }
        var resumed = success(call(HR, "/application/resume", resumeInput(stopped, "resume")));
        assertEquals(current.required("visitId"), resumed.required("visitId"));
        rejected(call(HR, "/offer/issue", issue));
        var old = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/offer/detail/{id}", offer)));
        assertFalse(old.required("canIssue").asBoolean());
        draft.put("expectedVersion", resumed.required("version").asLong());
        success(call(HR, "/offer/create", draft));
    }

    @Test
    void pauseRaceAndHandoff() throws Exception {
        var source = success(register("race"));
        var stop = pauseInput(HR, source, "race-stop");
        var move = command(source, "race-advance");
        move.put("targetStage", "INTERVIEW");
        var race = concurrently(() -> call(HR, "/application/pause", stop),
                () -> call(HR, "/application/advance", move));
        JsonNode paused;
        if (race.get(0).required("code").asInt() == 0) {
            paused = success(race.get(0));
            rejected(race.get(1));
        } else {
            rejected(race.get(0));
            paused = success(call(HR, "/application/pause", pauseInput(HR, success(race.get(1)), "pause-next")));
        }
        var lead = grant(company, "lead");
        lead.put("roleCode", "R03");
        lead.put("employeeId", BACKUP);
        lead.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN"));
        lead.put("fields", List.of());
        success(send(MANAGER, "grant", lead));
        var next = grant(company, "weak");
        next.put("employeeId", OTHER);
        next.put("actions", List.of("OPENING_READ", "APPLICATION_READ"));
        next.put("fields", List.of());
        success(send(MANAGER, "grant", next));
        long original = db.queryForObject("SELECT owner_assignment_id FROM t_opening", Long.class);
        var handoff = Map.of("openingId", opening, "expectedVersion", 1, "requestId", "handoff",
                "ownerEmployeeId", OTHER, "previousAssignmentId", original, "reason", "Change handler");
        rejected(call(BACKUP, "/opening/reassign", handoff));
        success(send(MANAGER, "revoke", Map.of("companyId", company, "assignmentId", original, "requestId", "lost",
                "expectedVersion", 1, "reason", "Handler unavailable")));
        var job = success(perform(BACKUP, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/opening/detail/{id}", opening)));
        assertTrue(job.required("needsReassignment").asBoolean());
        next.put("requestId", "strong");
        next.put("actions", BUSINESS);
        long assignment = success(send(MANAGER, "grant", next)).required("assignmentId").asLong();
        success(call(BACKUP, "/opening/reassign", handoff));
        assertEquals(assignment, db.queryForObject("SELECT handler_assignment_id FROM t_stage_pause", Long.class));
        assertEquals(original, db.queryForObject("SELECT created_assignment_id FROM t_stage_pause", Long.class));
        var resume = resumeInput(paused, "resume");
        denied(call(HR, "/application/resume", resume));
        denied(call(BACKUP, "/application/resume", resume));
        var resumed = success(call(OTHER, "/application/resume", resume));
        assertEquals(paused.required("visitId"), resumed.required("visitId"));
    }

    @Test
    void withdrawAndVerify() throws Exception {
        var source = success(register("legacy-default"));
        var other = command(source, "other");
        other.put("reasonCode", "OTHER");
        rejected(call(HR, "/application/eliminate", other));
        other.put("reason", "documented");
        success(call(HR, "/application/eliminate", other));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exit_reason='documented' AND reason IS NULL"));
        var first = success(register("withdraw"));
        var body = command(first, "withdraw");
        body.put("evidenceRef", "candidate");
        body.put("verifiedAt", "2099-01-01T00:00:00Z");
        rejected(call(HR, "/application/withdraw", body));
        body.put("verifiedAt", java.time.Instant.now().toString());
        body.put("evidenceRef", "https://example.invalid/document");
        rejected(call(HR, "/application/withdraw", body));
        body.put("evidenceRef", "candidate");
        denied(call(MANAGER, "/application/withdraw", body));
        var results = concurrently(() -> call(HR, "/application/withdraw", body),
                () -> call(HR, "/application/withdraw", body));
        var receipt = success(results.get(0));
        assertEquals(receipt, success(results.get(1)));
        assertEquals("WITHDRAWN", receipt.required("stage").asText());
        assertFalse(receipt.required("withdrawalPending").asBoolean());
        assertFalse(receipt.hasNonNull("visitId"));
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE command='WITHDRAW' AND evidence_ref='candidate' AND verified_at<=completed_at"));
        body.put("evidenceRef", "changed");
        rejected(call(HR, "/application/withdraw", body));
        body.put("evidenceRef", "candidate");
        body.put("expectedVersion", receipt.required("version").asLong());
        body.put("targetStage", "SCREENING");
        body.put("requestId", "reactivate-withdrawn");
        rejected(call(HR, "/application/reactivate", body));
        var page = success(call(HR, "/application/queryPage", Map.of("openingId", opening, "stage", "WITHDRAWN",
                "flowVersion", 1, "pageNum", 1, "pageSize", 10)));
        assertEquals(1, page.required("total").asInt());
    }

    @Test
    void eliminateAndReactivate() throws Exception {
        var old = success(register("old"));
        var oldDecision = command(old, "reject-legacy");
        oldDecision.put("reasonCode", "NOT_MATCH");
        success(call(HR, "/application/eliminate", oldDecision));
        ((ArrayNode) graph.required("reasons")).addObject().put("code", "MISMATCH").put("label", "Mismatch").put("needsNote", false);
        ((ArrayNode) graph.required("reasons")).addObject().put("code", "FULL").put("label", "Explain").put("needsNote", true);
        publishCustom(false);
        var first = success(register("new-record"));
        var move = command(first, "next");
        move.put("targetStage", "MEET");
        var current = success(call(HR, "/application/advance", move));
        var close = command(current, "eliminate");
        close.put("reasonCode", "FULL");
        rejected(call(HR, "/application/eliminate", close));
        close.put("reasonCode", "MISMATCH");
        denied(call(MANAGER, "/application/eliminate", close));
        var preview = command(current, "preview");
        preview.remove("requestId");
        preview.put("action", "ELIMINATE");
        assertTrue(success(call(HR, "/application/actionPreview", preview)).required("allowed").asBoolean());
        var race = concurrently(() -> call(HR, "/application/eliminate", close),
                () -> call(HR, "/application/eliminate", close));
        var ended = success(race.get(0));
        assertEquals(ended, success(race.get(1)));
        assertEquals("ELIMINATED", ended.required("stage").asText());
        assertFalse(ended.hasNonNull("visitId"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_application a JOIN t_stage_visit v USING(application_id)
                WHERE a.stage='ELIMINATED' AND v.exit_action='ELIMINATE' AND v.reason_code='MISMATCH'
                  AND a.terminal_at=v.exited_at AND a.terminal_recorded_at=v.exit_recorded_at
                """));
        var card = success(call(HR, "/application/queryPage", Map.of("openingId", opening, "stage", "ELIMINATED",
                "flowVersion", 2, "pageNum", 1, "pageSize", 10))).required("list").required(0);
        assertFalse(card.hasNonNull("visitId"));
        assertEquals(current.required("visitId"), card.required("terminalVisitId"));
        var resume = command(current, "reactivate");
        resume.put("expectedVersion", ended.required("version").asLong());
        resume.put("targetStage", "CHECK");
        resume.put("evidenceRef", "renewed-intent");
        rejected(call(HR, "/application/reactivate", resume));
        resume.put("verifiedAt", java.time.Instant.now().minusSeconds(1).toString());
        resume.put("evidenceRef", "../document");
        rejected(call(HR, "/application/reactivate", resume));
        resume.put("evidenceRef", "renewed-intent");
        denied(call(MANAGER, "/application/reactivate", resume));
        var invalid = new HashMap<>(resume);
        invalid.put("visitId", first.required("visitId").asLong());
        rejected(call(HR, "/application/reactivate", invalid));
        invalid = new HashMap<>(resume);
        invalid.put("targetStage", "ARRIVED");
        rejected(call(HR, "/application/reactivate", invalid));
        preview.put("action", "REACTIVATE");
        preview.put("expectedVersion", ended.required("version").asLong());
        assertEquals(2, success(call(HR, "/application/actionPreview", preview)).required("targets").size());
        var competing = new HashMap<>(resume);
        competing.put("requestId", "again");
        var results = concurrently(() -> call(HR, "/application/reactivate", resume),
                () -> call(HR, "/application/reactivate", competing));
        int winner = results.get(0).required("code").asInt() == 0 ? 0 : 1;
        var renewed = success(results.get(winner));
        rejected(results.get(1 - winner));
        assertEquals("CHECK", renewed.required("stage").asText());
        assertNotEquals(first.required("visitId"), renewed.required("visitId"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_stage_visit v JOIN t_stage_visit original ON original.visit_id=v.reactivated_from_visit_id
                JOIN t_advance_receipt r ON r.result_visit_id=v.visit_id
                WHERE original.reason_code='MISMATCH' AND v.exited_at IS NULL AND v.reason IS NULL
                AND r.evidence_ref='renewed-intent' AND r.verified_at<=r.completed_at
                """));
        assertEquals(ended, success(call(HR, "/application/eliminate", close)));
        var accepted = winner == 0 ? resume : competing;
        assertEquals(renewed, success(call(HR, "/application/reactivate", accepted)));
        var reduced = BUSINESS.stream().filter(a -> !a.equals("APPLICATION_REACTIVATE") && !a.equals("APPLICATION_ELIMINATE"))
                .sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE employee_id=? AND company_id=?",
                String.join(",", reduced), HR, company);
        denied(call(HR, "/application/reactivate", accepted));
        denied(call(HR, "/application/eliminate", close));
    }

    private void publishReturnFlow() throws Exception {
        ((ArrayNode) graph.required("reasons")).addObject().put("code", "RECHECK").put("label", "Recheck").put("needsNote", true);
        var edge = ((ArrayNode) graph.required("edges")).addObject();
        edge.put("from", "MEET").put("to", "CHECK").put("action", "RETURN")
                .put("permission", "APPLICATION_RETURN_STAGE").put("reasonRequired", true);
        edge.putArray("roles").add("R04");
        edge.putArray("conditions");
        edge.putArray("reasonCodes").add("RECHECK");
        publishCustom(false);
    }

    @Test
    void authorizedFunnelCounts() throws Exception {
        publishReturnFlow();
        var first = success(register("screen-and-repeat"));
        var second = success(register("screen-only"));
        var third = success(register("screen-and-meet"));
        for (var row : List.of(first, third)) {
            var move = command(row, "to-meet-" + row.required("applicationId").asLong());
            move.put("targetStage", "MEET");
            var meet = success(call(HR, "/application/advance", move));
            if (row != first) continue;
            var back = command(meet, "back");
            back.putAll(Map.of("targetStage", "CHECK", "reasonCode", "RECHECK", "reason", "Review again"));
            var returned = success(call(HR, "/application/returnStage", back));
            var repeat = command(returned, "repeat");
            repeat.put("targetStage", "MEET");
            success(call(HR, "/application/advance", repeat));
        }
        var nodes = (ArrayNode) graph.required("nodes");
        var links = (ArrayNode) graph.required("edges");
        nodes.remove(0);
        ((ObjectNode) nodes.required(0)).put("start", true).put("key", "DIRECT");
        links.remove(links.size() - 1);
        links.remove(0);
        ((ObjectNode) links.required(0)).put("from", "DIRECT");
        var revision = success(call(MANAGER, FLOW + "save", draft("direct"))).required("flowRevisionId").asLong();
        success(call(MANAGER, FLOW + "publish", decision(revision, 1, "publish-direct")));
        success(call(HR, "/opening/bindFlow", bind(revision, 2, "bind-direct")));
        var direct = success(register("direct-application"));
        var mapping = new HashMap<String, String>();
        for (long id : db.queryForList("SELECT flow_revision_id FROM t_flow_revision WHERE company_id=? AND status='PUBLISHED'", Long.class, company)) {
            var flow = detail(id);
            for (var node : flow.required("definition").required("nodes"))
                mapping.put(flow.required("flowVersion").asText() + "-" + node.required("key").asText(),
                        node.required("metricKey").asText());
        }
        int screening = 0, converted = 0, interviewed = 0, visits = 0;
        for (var receipt : List.of(first, second, third, direct)) {
            long id = receipt.required("applicationId").asLong();
            denied(perform(OTHER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/{id}", id)));
            var row = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/{id}", id)));
            boolean screened = false, met = false, follows = false;
            for (var visit : row.required("history")) {
                var metric = mapping.get(visit.required("flowVersion").asText() + "-" + visit.required("stage").asText());
                if ("SCREENING".equals(metric)) screened = true;
                if ("INTERVIEW".equals(metric)) {
                    follows |= screened;
                    met = true;
                    visits++;
                }
            }
            if (screened) screening++;
            if (follows) converted++;
            if (met) interviewed++;
        }
        assertEquals(List.of(3, 2, 3, 4), List.of(screening, converted, interviewed, visits));
    }

    @Test
    void screeningReentry() throws Exception {
        publishReturnFlow();
        var intake = success(register("screen-reentry"));
        long id = intake.required("applicationId").asLong();
        db.update("""
                INSERT INTO t_screen_round(company_id,application_id,visit_id,resume_id,round_no,approved_summary,
                    issued_by,decision,basis,reviewed_by,reviewed_at)
                SELECT company_id,application_id,?,resume_id,1,'数据分析',?,'PASS','first visit',?,now()
                FROM t_application WHERE application_id=?
                """,intake.required("visitId").asLong(),HR,HR,id);
        var advance = command(intake,"meet");
        advance.put("targetStage","MEET");
        var meeting = success(call(HR,"/application/advance",advance));
        var back = command(meeting,"check-again");
        back.putAll(Map.of("targetStage","CHECK","reasonCode","RECHECK","reason","New visit"));
        var returned = success(call(HR,"/application/returnStage",back));
        var retry = command(returned,"second-meet");
        retry.put("targetStage","MEET");
        var blocked = call(HR,"/application/advance",retry);
        rejected(blocked);
        assertTrue(blocked.path("msg").asText().contains("筛选复核"));
    }

    @Test
    void returnAndScheduleRace() throws Exception {
        publishReturnFlow();
        var interviewer = grant(company, "reviewer");
        interviewer.put("roleCode", "R09");
        interviewer.put("employeeId", OTHER);
        interviewer.put("actions", List.of("INTERVIEW_RESULT"));
        interviewer.put("fields", List.of());
        success(send(MANAGER, "grant", interviewer));

        var intake = success(register("return-intake"));
        var advance = command(intake, "advance");
        advance.put("targetStage", "MEET");
        var meeting = success(call(HR, "/application/advance", advance));
        var draft = command(meeting, "old-draft");
        draft.putAll(Map.of("amount", "1000.00", "currency", "EUR", "period", "YEAR",
                "seatId", db.queryForObject("SELECT seat_id FROM t_opening_seat", Long.class)));
        var offer = success(call(HR, "/offer/create", draft));
        var preview = command(meeting, "preview");
        preview.remove("requestId");
        preview.put("action", "RETURN");
        denied(call(OTHER, "/application/actionPreview", preview));
        var plan = success(call(HR, "/application/actionPreview", preview));
        assertTrue(plan.required("allowed").asBoolean());
        assertEquals("CHECK", plan.required("targets").required(0).required("targetStage").asText());
        var back = command(meeting, "back");
        back.put("targetStage", "CHECK");
        back.put("reasonCode", "RECHECK");
        rejected(call(HR, "/application/returnStage", back));
        back.put("reason", "Review again");
        denied(call(OTHER, "/application/returnStage", back));
        var schedule = command(meeting, "plan-meeting");
        schedule.putAll(Map.of("interviewerEmployeeId", OTHER, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West"));
        var race = concurrently(() -> call(HR, "/application/returnStage", back),
                () -> call(HR, "/interview/schedule", schedule));
        assertEquals(1, race.stream().filter(r -> r.required("code").asInt() == 0).count());
        if (race.get(1).required("code").asInt() == 0) {
            var scheduled = success(race.get(1));
            assertFalse(success(call(HR, "/application/actionPreview", preview)).required("allowed").asBoolean());
            rejected(call(HR, "/application/returnStage", back));
            completeMeeting(scheduled, "first");
        }
        var restored = success(call(HR, "/application/returnStage", back));
        assertEquals(restored, success(call(HR, "/application/returnStage", back)));
        assertNotEquals(intake.required("visitId"), restored.required("visitId"));
        advance.put("requestId", "old-tab");
        rejected(call(HR, "/application/advance", advance));
        var again = command(restored, "again");
        again.put("targetStage", "MEET");
        var current = success(call(HR, "/application/advance", again));
        assertNotEquals(meeting.required("visitId"), current.required("visitId"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exit_action='RETURN' AND reason_code='RECHECK'"));
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE command='RETURN' AND source_visit_id!=result_visit_id"));
        var old = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/offer/detail/{id}", offer.required("offerId").asLong())));
        assertFalse(old.required("canIssue").asBoolean());
        assertFalse(old.required("currentVisit").asBoolean());
        var next = new HashMap<>(schedule);
        next.putAll(command(current, "second-meeting"));
        var planned = success(call(HR, "/interview/schedule", next));
        var newPreview = new HashMap<>(preview);
        newPreview.put("visitId", current.required("visitId").asLong());
        newPreview.put("expectedVersion", current.required("version").asLong());
        assertFalse(success(call(HR, "/application/actionPreview", newPreview)).required("allowed").asBoolean());
        completeMeeting(planned, "second");
        var secondReturn = new HashMap<>(back);
        secondReturn.putAll(command(current, "back-again"));
        success(call(HR, "/application/returnStage", secondReturn));
        assertEquals(planned, success(call(HR, "/interview/schedule", next)));
        var newCycle = success(call(HR, "/application/returnStage", secondReturn));
        var nextAdvance = command(newCycle, "cycle-3");
        nextAdvance.put("targetStage", "MEET");
        var third = success(call(HR, "/application/advance", nextAdvance));
        next.putAll(command(third, "third-meeting"));
        var last = success(call(HR, "/interview/schedule", next));
        assertNotEquals(planned.required("interviewId"), last.required("interviewId"));
        assertEquals(0, count("""
                SELECT count(*) FROM t_interview i JOIN t_interview_participation p USING(interview_id)
                JOIN t_interview_evaluation e USING(participation_id) JOIN t_stage_visit v USING(visit_id)
                WHERE v.exited_at IS NULL
                """));
    }

    private void completeMeeting(JsonNode scheduled, String key) throws Exception {
        var id = scheduled.required("participationId").asLong();
        success(call(HR, "/interview/result", Map.of("participationId", id, "expectedVersion", 1, "requestId", "attend-" + key,
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", "2025-01-01T02:15:00Z")));
        success(call(OTHER, "/interview/result", Map.of("participationId", id, "expectedVersion", 2,
                "requestId", "evaluate-" + key, "operation", "EVALUATION", "conclusion", "Review")));
    }

    private record Panel(JsonNode application, JsonNode participation, long missingId, Map<String,Object> move) {}

    private Panel waiverPanel() throws Exception {
        publishCustom(true);
        var approvals = bean(RecruitingApprovalProperties.class).getApprovals();
        approvals.get(0).setInterviewerEmployeeIds(List.of(OTHER,BACKUP));
        for (long actor : List.of(OTHER,BACKUP)) {
            var grant = grant(company,"panel-" + actor);
            grant.put("roleCode","R09");
            grant.put("employeeId",actor);
            grant.put("actions",List.of("INTERVIEW_RESULT"));
            grant.put("fields",List.of());
            success(send(MANAGER,"grant",grant));
        }
        var application = success(register("waiver"));
        var plan = command(application,"panel");
        plan.putAll(Map.of("interviewerEmployeeId", OTHER, "additionalScorers", List.of(BACKUP),
                "startLocal","2025-01-01T10:00:00","endLocal","2025-01-01T11:00:00",
                "zoneId","Asia/Shanghai","location","fixture"));
        var planned = success(call(HR,"/interview/schedule",plan));
        var present = success(call(HR,"/interview/result",Map.of("participationId",planned.get("participationId").asLong(),
                "expectedVersion",1,"requestId","attended","operation","ATTENDANCE","attendance","PRESENT",
                "actualAt","2025-01-01T02:10:00Z")));
        long missing = db.queryForObject("SELECT participation_id FROM t_interview_participation WHERE interviewer_employee_id=?",Long.class,BACKUP);
        var move = command(application,"proceed");
        move.put("targetStage","MEET");
        return new Panel(application,present,missing,move);
    }

    private JsonNode panelScore(long reviewer, long participationId) throws Exception {
        return call(reviewer,"/interview/result",Map.of("participationId",participationId,"expectedVersion",2,
                "requestId","score","operation","EVALUATION","score",4,"conclusion","Shared sample"));
    }

    private Map<String,Object> waiverMove(Panel panel, long id, long version, String reason) {
        var body = new HashMap<>(panel.move());
        body.put("reviewWaivers",List.of(Map.of("participationId",id,"version",version,"reason",reason)));
        return body;
    }

    @Test
    void waiverRequiresEligibleRoundCurrentOwnerAndActualTransition() throws Exception {
        var panel = waiverPanel();
        var move = waiverMove(panel,panel.missingId(),2,"Reviewer unavailable");
        var zero = new HashMap<>(move);
        zero.put("reviewWaivers",List.of(Map.of("participationId",panel.missingId(),"version",2,"reason","Unavailable"),
                Map.of("participationId",panel.participation().get("participationId").asLong(),"version",2,"reason","Unavailable")));
        rejected(call(HR,"/application/advance",zero));
        success(panelScore(OTHER,panel.participation().get("participationId").asLong()));
        var query = Map.of("openingId",opening,"stage","CHECK","flowVersion",2,"pageNum",1,"pageSize",10);
        var card = success(call(HR,"/application/queryPage",query)).required("list").required(0);
        assertEquals("MEET",card.required("waiverTargets").required(0).required("targetStage").asText());
        assertEquals(panel.missingId(),card.required("missingReviews").required(0).required("participationId").asLong());
        rejected(call(HR,"/application/advance",panel.move()));
        denied(call(BACKUP,"/application/advance",move));
        assertEquals(1,db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id=342"));
        try {
            denied(call(HR,"/application/advance",move));
            var noAction = success(call(HR,"/application/queryPage",query)).required("list").required(0);
            assertTrue(noAction.required("missingReviews").isEmpty());
        } finally {
            db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,342)");
        }
        rejected(call(HR,"/application/advance",waiverMove(panel,panel.missingId(),1,"Stale")));
        rejected(call(HR,"/application/advance",waiverMove(panel,panel.missingId(),2,"   ")));
        var invalid = new HashMap<>(move);
        invalid.put("targetStage","ARRIVED");
        rejected(call(HR,"/application/advance",invalid));
        assertEquals(0,count("SELECT count(*) FROM t_interview_waiver"));
        assertEquals(1,count("SELECT count(*) FROM t_interview_evaluation"));
        db.execute("ALTER TABLE t_interview_waiver ADD CONSTRAINT fixture_reject_waiver CHECK (reason <> 'Reviewer unavailable')");
        try {
            rejected(call(HR,"/application/advance",move));
            assertEquals("CHECK",db.queryForObject("SELECT stage FROM t_application WHERE application_id=?",String.class,
                    panel.application().get("applicationId").asLong()));
            assertEquals(0,count("SELECT count(*) FROM t_advance_receipt WHERE request_id='proceed'"));
        } finally {
            db.execute("ALTER TABLE t_interview_waiver DROP CONSTRAINT fixture_reject_waiver");
        }
        var replies = concurrently(() -> call(HR,"/application/advance",move),() -> call(HR,"/application/advance",move));
        assertEquals(success(replies.get(0)),success(replies.get(1)));
        assertEquals(success(replies.get(0)), success(audited(HR,post("/application/advance")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(move)),null,"Reviewer unavailable")));
        assertEquals("MEET",db.queryForObject("SELECT stage FROM t_application WHERE application_id=?",String.class,
                panel.application().get("applicationId").asLong()));
        assertEquals(1,count("SELECT count(*) FROM t_interview_waiver"));
        assertEquals("Reviewer unavailable",db.queryForObject("SELECT reason FROM t_interview_waiver WHERE actor_id=? AND participation_id=?",
                String.class,HR,panel.missingId()));
        rejected(call(HR,"/application/advance",waiverMove(panel,panel.missingId(),2,"Altered replay")));
        var summary = success(call(HR,"/interview/reviewSummary",Map.of("interviewId",panel.participation().required("interviewId").asLong())));
        assertEquals(1,summary.required("submittedCount").asInt());
        assertEquals(2,summary.required("scorerCount").asInt());
        assertTrue(summary.findValues("waived").stream().anyMatch(JsonNode::asBoolean));
        assertEquals(List.of("Reviewer unavailable"),summary.findValuesAsText("waiverReason"));
        assertEquals(HR,summary.findValue("waivedBy").asLong());
        assertDoesNotThrow(() -> java.time.Instant.parse(summary.findValue("waivedAt").asText()));
        var scorerView = success(call(OTHER,"/interview/reviewSummary",Map.of("interviewId",panel.participation().required("interviewId").asLong())));
        for (String key : List.of("waiverReason","waivedBy","waivedAt")) assertTrue(scorerView.findValues(key).isEmpty());
        assertFalse(scorerView.toString().contains("Reviewer unavailable"));
        assertEquals(1,count("SELECT count(*) FROM t_interview_evaluation"));
        var visit = panel.application().required("visitId").asLong();
        var facts = bean(org.openats.modules.application.api.VisitFacts.class).interviews(company,List.of(visit));
        assertTrue(facts.completed().contains(visit));
        assertFalse(facts.pending().contains(visit));
        assertFalse(facts.waivable().containsKey(visit));
        var duties = bean(org.openats.modules.interview.service.InterviewOpeningDutyService.class);
        var closure = duties.inspectOpening(company,opening,HR).stream()
                .filter(item -> item.id().equals(panel.missingId()) && item.type().equals("INTERVIEW")).findFirst().orElseThrow();
        assertTrue(closure.finished());
        assertTrue(duties.inspect(company,visit,1L,HR).isEmpty());
        for (long actor : List.of(HR,BACKUP)) {
            var list = success(call(actor,"/interview/queryPage",Map.of("companyId",company,"pageNum",1,"pageSize",10))).required("list");
            var waivedRow = java.util.stream.StreamSupport.stream(list.spliterator(),false)
                    .filter(item -> item.required("participationId").asLong()==panel.missingId()).findFirst().orElseThrow();
            assertTrue(waivedRow.required("reviewWaived").asBoolean());
            assertFalse(waivedRow.required("canEvaluate").asBoolean());
            assertFalse(waivedRow.required("evaluated").asBoolean());
        }
        rejected(panelScore(BACKUP,panel.missingId()));
    }

    @Test
    void oneReviewedRoundCannotWaiveAnotherRoundWithNoReviews() throws Exception {
        var panel = waiverPanel();
        success(panelScore(OTHER,panel.participation().get("participationId").asLong()));
        var secondPlan = command(panel.application(),"round-two");
        secondPlan.putAll(Map.of("roundNo",2,"interviewerEmployeeId",OTHER,"location","Room 2",
                "startLocal","2025-01-02T10:00:00","endLocal","2025-01-02T11:00:00","zoneId","Asia/Shanghai"));
        var second = success(call(HR,"/interview/schedule",secondPlan));
        long secondId = second.required("participationId").asLong();
        success(call(HR,"/interview/result",Map.of("participationId",secondId,"expectedVersion",1,
                "requestId","second-attendance","operation","ATTENDANCE","attendance","PRESENT","actualAt","2025-01-02T02:15:00Z")));
        var both = new HashMap<>(panel.move());
        both.put("reviewWaivers",List.of(Map.of("participationId",panel.missingId(),"version",2,"reason","Unavailable"),
                Map.of("participationId",secondId,"version",2,"reason","Unavailable")));
        rejected(call(HR,"/application/advance",both));
        var query = Map.of("openingId",opening,"stage","CHECK","flowVersion",2,"pageNum",1,"pageSize",10);
        var card = success(call(HR,"/application/queryPage",query)).required("list").required(0);
        assertTrue(card.required("waiverTargets").isEmpty());
        assertEquals(0,count("SELECT count(*) FROM t_interview_waiver"));
        success(call(OTHER,"/interview/result",Map.of("participationId",secondId,"expectedVersion",2,
                "requestId","second-score","operation","EVALUATION","score",4,"conclusion","Round two completed")));
        success(call(HR,"/application/advance",waiverMove(panel,panel.missingId(),2,"Unavailable")));
        assertEquals(2,count("SELECT count(*) FROM t_interview_evaluation"));
        assertEquals(1,count("SELECT count(*) FROM t_interview_waiver"));
    }

    @Test
    void lateReviewRacingWaiverHasOneOutcome() throws Exception {
        var panel = waiverPanel();
        success(panelScore(OTHER,panel.participation().get("participationId").asLong()));
        var move = waiverMove(panel,panel.missingId(),2,"Reviewer unavailable");
        var replies = concurrently(() -> call(HR,"/application/advance",move),() -> panelScore(BACKUP,panel.missingId()));
        boolean waived = replies.get(0).required("code").asInt()==0;
        assertNotEquals(waived,replies.get(1).required("code").asInt()==0);
        assertEquals(waived ? 1 : 0,count("SELECT count(*) FROM t_interview_waiver"));
        assertEquals(waived ? 1 : 2,count("SELECT count(*) FROM t_interview_evaluation"));
        if (!waived) success(call(HR,"/application/advance",panel.move()));
    }

    @Test
    void interviewEvidenceIsVisitSpecific() throws Exception {
        publishCustom(true);
        var interviewer = grant(company, "interviewer");
        interviewer.put("roleCode", "R09");
        interviewer.put("employeeId", OTHER);
        interviewer.put("actions", List.of("INTERVIEW_RESULT"));
        interviewer.put("fields", List.of());
        success(send(MANAGER, "grant", interviewer));
        var first = success(register("first"));
        success(register("second"));
        var move = command(first, "advance");
        move.put("targetStage", "MEET");
        rejected(call(HR, "/application/advance", move));
        var request = command(first, "schedule");
        request.putAll(Map.of("interviewerEmployeeId", OTHER, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West"));
        var duplicate = new HashMap<>(request);
        duplicate.put("requestId", "schedule-alt");
        var replies = concurrently(() -> call(HR, "/interview/schedule", request),
                () -> call(HR, "/interview/schedule", duplicate));
        int winner = replies.get(0).required("code").asInt() == 0 ? 0 : 1;
        var original = winner == 0 ? request : duplicate;
        var planned = success(replies.get(winner));
        rejected(replies.get(1 - winner));
        assertEquals(1, count("SELECT count(*) FROM t_interview_receipt WHERE digest_version=2"));
        var withdrawal = command(first, "blocked-withdrawal");
        withdrawal.put("verifiedAt", java.time.Instant.now().toString());
        withdrawal.put("evidenceRef", "intent");
        rejected(call(HR, "/application/withdraw", withdrawal));
        var attended = success(call(HR, "/interview/result", Map.of("participationId",
                planned.required("participationId").asLong(), "expectedVersion", 1, "requestId", "attendance",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", "2025-01-01T02:15:00Z")));
        rejected(call(HR, "/application/advance", move));
        var evaluation = Map.of("participationId", attended.required("participationId").asLong(),
                "expectedVersion", 2, "requestId", "evaluate", "operation", "EVALUATION", "conclusion", "Approved");
        denied(call(HR, "/interview/result", evaluation));
        success(call(OTHER, "/interview/result", evaluation));
        var page = success(call(HR, "/application/queryPage", Map.of("openingId", opening,
                "stage", "CHECK", "flowVersion", 2, "pageNum", 1, "pageSize", 10)));
        assertEquals(2, page.required("total").asInt());
        for (var row : page.required("list"))
            assertEquals(row.required("applicationId").equals(first.required("applicationId")), row.required("canAdvance").asBoolean());
        var moved = success(call(HR, "/application/advance", move));
        assertEquals(planned, success(call(HR, "/interview/schedule", original)));
        var next = new HashMap<>(original);
        next.put("requestId", "next-plan");
        next.put("expectedVersion", 2);
        rejected(call(HR, "/interview/schedule", next));
        next.put("visitId", moved.required("visitId").asLong());
        success(call(HR, "/interview/schedule", next));
        assertEquals(2, count("SELECT count(DISTINCT visit_id) FROM t_interview"));
        var sessions = success(call(OTHER, "/interview/queryPage", page(company))).required("list");
        assertEquals(2, sessions.size());
        for (var session : sessions) {
            boolean current = session.required("visitId").equals(moved.required("visitId"));
            assertEquals(current, session.required("currentVisit").asBoolean());
            assertEquals(!current, session.required("evaluated").asBoolean());
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"true,false", "false,false", "false,true", "true,true"})
    void customVisitOfferLifecycle(boolean accepted, boolean withdraw) throws Exception {
        publishCustom(false);
        var rule = new org.openats.modules.offer.config.OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(WEST);
        rule.setVersion("v1");
        rule.setApprovalMode("EXEMPT");
        rule.setIssueEnabled(true);
        bean(org.openats.modules.offer.config.OfferProperties.class).setRules(List.of(rule));
        var intake = success(register("applicant"));
        var move = command(intake, "advance");
        move.put("targetStage", "MEET");
        var moved = success(call(HR, "/application/advance", move));
        var interviewer = grant(company, "after-issue");
        interviewer.put("roleCode", "R09");
        interviewer.put("employeeId", OTHER);
        interviewer.put("actions", List.of("INTERVIEW_RESULT"));
        interviewer.put("fields", List.of());
        success(send(MANAGER, "grant", interviewer));
        var schedule = command(moved, "before-issue");
        schedule.putAll(Map.of("interviewerEmployeeId", OTHER, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West"));
        long participant = success(call(HR, "/interview/schedule", schedule)).required("participationId").asLong();
        var draft = command(moved, "draft");
        draft.putAll(Map.of("amount", "1000.00", "currency", "EUR", "period", "YEAR",
                "seatId", db.queryForObject("SELECT seat_id FROM t_opening_seat", Long.class)));
        var stale = new HashMap<>(draft);
        stale.put("visitId", intake.required("visitId").asLong());
        rejected(call(HR, "/offer/create", stale));
        long offer = success(call(HR, "/offer/create", draft)).required("offerId").asLong();
        var issue = Map.of("offerId", offer, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "issue");
        dynamicEnabled = false;
        var disabled = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/offer/detail/{id}", offer)));
        assertFalse(disabled.required("canIssue").asBoolean());
        rejected(call(HR, "/offer/issue", issue));
        dynamicEnabled = true;
        var sent = success(call(HR, "/offer/issue", issue));
        assertEquals(sent, success(call(HR, "/offer/issue", issue)));
        var original = success(call(HR, "/interview/queryPage", page(company))).required("list").required(0);
        assertFalse(original.required("currentVisit").asBoolean());
        assertTrue(original.required("issuedVisit").asBoolean());
        assertTrue(original.required("canAttend").asBoolean());
        var attend = Map.of("participationId", participant, "expectedVersion", 1, "requestId", "post-attend",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", "2025-01-01T02:15:00Z");
        denied(call(OTHER, "/interview/result", attend));
        success(call(HR, "/interview/result", attend));
        var mine = success(call(OTHER, "/interview/queryPage", page(company))).required("list").required(0);
        assertTrue(mine.required("canEvaluate").asBoolean());
        assertEquals(moved.required("visitId"), mine.required("visitId"));
        var evaluate = Map.of("participationId", participant, "expectedVersion", 2, "requestId", "post-eval",
                "operation", "EVALUATION", "conclusion", "Approved");
        denied(call(HR, "/interview/result", evaluate));
        success(call(OTHER, "/interview/result", evaluate));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE stage='WAIT_RESPONSE' AND exited_at IS NULL"));
        var action = new HashMap<String, Object>(Map.of("offerId", offer, "contentVersion", 1,
                "expectedVersion", 2, "occupationId", sent.required("occupationId").asLong(), "requestId", "reply",
                "decision", accepted ? "ACCEPT" : "REJECT", "issueSeq", 1, "respondedAt", sent.required("issuedAt").asText(),
                "evidence", "verified"));
        if (withdraw && !accepted) {
            recordIntent("WAIT_RESPONSE", offer);
            action.put("decision", "ACCEPT");
            rejected(call(HR, "/offer/respondOffline", action));
            action.put("decision", "REJECT");
        }
        success(call(HR, "/offer/respondOffline", action));
        var view = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/offer/detail/{id}", offer)));
        assertEquals(2, view.required("flowVersion").asInt());
        assertEquals(1, view.required("contentVersion").asInt());
        assertEquals(moved.required("visitId"), view.required("visitId"));
        assertFalse(view.required("currentVisit").asBoolean());
        action.remove("decision");
        action.remove("respondedAt");
        action.remove("issueSeq");
        action.put("expectedVersion", 3);
        action.put("requestId", "confirm");
        if (accepted) {
            action.put("onboardingId", view.required("onboardingId").asLong());
            action.put("actualDate", java.time.Instant.parse(sent.required("issuedAt").asText())
                    .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
            if (withdraw) {
                recordIntent("PENDING_ARRIVAL", offer);
                rejected(call(HR, "/offer/confirmArrival", action));
                assertEquals("OCCUPIED", db.queryForObject("SELECT status FROM t_opening_seat", String.class));
                assertEquals("PENDING_ARRIVAL", db.queryForObject("SELECT stage FROM t_application", String.class));
                return;
            }
            success(call(HR, "/offer/confirmArrival", action));
        } else {
            action.put("responseId", view.required("responseId").asLong());
            action.put("revoked", true);
            assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
            success(call(HR, "/offer/confirmRelease", action));
        }
        assertEquals(accepted ? "ARRIVED" : "REJECTED", db.queryForObject("SELECT stage FROM t_application", String.class));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE terminal_at IS NOT NULL AND terminal_recorded_at IS NOT NULL"));
        var forbidden = command(moved, "cannot-reactivate-offer");
        forbidden.put("expectedVersion", db.queryForObject("SELECT version FROM t_application", Long.class));
        forbidden.put("targetStage", "CHECK");
        forbidden.put("evidenceRef", "unrelated");
        forbidden.put("verifiedAt", java.time.Instant.now().minusSeconds(1).toString());
        rejected(call(HR, "/application/reactivate", forbidden));
        assertEquals(accepted ? 4 : 3, count("SELECT count(*) FROM t_stage_visit WHERE flow_version=2"));
        assertEquals(0, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL OR flow_version!=2"));
        assertEquals(accepted ? "FILLED" : "OPEN", db.queryForObject("SELECT status FROM t_opening_seat", String.class));
    }

    @Test
    void dynamicBoardAndFirstVisit() throws Exception {
        dynamicEnabled = true;
        var first = (ObjectNode) graph.required("nodes").required(0);
        var second = (ObjectNode) graph.required("nodes").required(1);
        first.put("key", "INTAKE").put("label", "Intake");
        second.put("key", "ONSITE").put("label", "On site");
        var advance = (ObjectNode) graph.required("edges").required(0);
        advance.put("from", "INTAKE").put("to", "ONSITE").put("reasonRequired", true);
        advance.putArray("reasonCodes").add("READY");
        ((ArrayNode) graph.required("reasons")).addObject().put("code", "READY").put("label", "Ready").put("needsNote", true);
        ((ObjectNode) graph.required("edges").required(1)).put("from", "ONSITE");
        long revision = success(call(MANAGER, FLOW + "save", draft("custom"))).required("flowRevisionId").asLong();
        success(call(MANAGER, FLOW + "publish", decision(revision, 1, "publish")));
        var old = success(register("legacy"));
        success(call(HR, "/opening/bindFlow", bind(revision, 1, "custom")));
        var result = success(register("custom-application"));
        assertEquals("INTAKE", result.required("stage").asText());
        assertEquals(2, result.required("flowVersion").asInt());
        long application = result.required("applicationId").asLong();
        long visit = result.required("visitId").asLong();
        assertTrue(visit > 0);
        var lookup = Map.of("openingId", opening);
        denied(call(MANAGER, "/application/boardFlows", lookup));
        var versions = success(call(HR, "/application/boardFlows", lookup));
        assertEquals(2, versions.size());
        assertEquals(2, versions.required(0).required("flowVersion").asInt());
        assertFalse(versions.toString().contains("reasonCodes"));
        var page = new HashMap<String, Object>(Map.of("openingId", opening, "stage", "INTAKE",
                "flowVersion", 2, "pageNum", 1, "pageSize", 1));
        var card = success(call(HR, "/application/queryPage", page)).required("list").required(0);
        assertEquals("Intake", card.required("stageLabel").asText());
        assertEquals(visit, card.required("visitId").asLong());
        assertEquals("ONSITE", card.required("targets").required(0).required("targetStage").asText());
        success(call(HR, "/opening/bindFlow", bind(initial, 2, "restore")));
        assertEquals(result, success(register("custom-application")));
        assertEquals(old, success(register("legacy")));
        success(call(MANAGER, FLOW + "retire", decision(revision, 2, "retire")));
        var move = new HashMap<String, Object>(Map.of("applicationId", application, "targetStage", "ONSITE",
                "expectedVersion", 1, "requestId", "custom-move"));
        rejected(call(HR, "/application/advance", move));
        move.put("flowVersion", 2);
        move.put("visitId", visit + 1);
        rejected(call(HR, "/application/advance", move));
        move.put("visitId", visit);
        rejected(call(HR, "/application/advance", move));
        move.put("reasonCode", "READY");
        rejected(call(HR, "/application/advance", move));
        move.put("reason", "Confirmed");
        var replies = concurrently(() -> call(HR, "/application/advance", move),
                () -> call(HR, "/application/advance", move));
        var moved = success(replies.get(0));
        assertEquals(moved, success(replies.get(1)));
        assertNotEquals(visit, moved.required("visitId").asLong());
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE digest_version=2 AND target_stage='ONSITE'"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE reason_code='READY' AND exit_action='ADVANCE'"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE stage='ONSITE' AND flow_version=2 AND exited_at IS NULL"));
        var detail = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/application/detail/{id}", application)));
        assertEquals("On site", detail.required("stageLabel").asText());
        assertEquals("Intake", detail.required("history").required(0).required("stageLabel").asText());
        assertEquals(0, success(call(HR, "/application/queryPage", page)).required("total").asInt());
        page.remove("stage");
        page.remove("flowVersion");
        for (String capability : List.of("SCHEDULE", "DRAFT")) {
            page.put("capability", capability);
            var selected = success(call(HR, "/application/queryPage", page));
            assertEquals(1, selected.required("total").asInt());
            assertEquals("ONSITE", selected.required("list").required(0).required("stage").asText());
        }
        move.put("reasonCode", "OTHER");
        rejected(call(HR, "/application/advance", move));
        dynamicEnabled = false;
        for (String capability : List.of("SCHEDULE", "DRAFT")) {
            page.put("capability", capability);
            assertEquals(0, success(call(HR, "/application/queryPage", page)).required("total").asInt());
        }
    }

    @Test
    void flowLifecycleAndBinding() throws Exception {
        var companyPage = page(company);
        denied(call(HR, FLOW + "queryPage", companyPage));
        denied(call(HR, FLOW + "detail", Map.of("companyId", company, "flowRevisionId", initial)));
        denied(call(SECOND_MANAGER, FLOW + "detail", Map.of("companyId", north, "flowRevisionId", initial)));
        var old = success(register("old"));
        var draft = draft("copy");
        denied(call(HR, FLOW + "save", draft));
        var saves = concurrently(() -> call(MANAGER, FLOW + "save", draft), () -> call(MANAGER, FLOW + "save", draft));
        var saved = success(saves.get(0));
        assertEquals(saved, success(saves.get(1)));
        long id = saved.required("flowRevisionId").asLong();
        assertEquals(2, saved.required("flowVersion").asInt());
        assertEquals("DEFAULT", detail(id).required("flowKey").asText());
        companyPage.put("openingId", opening);
        assertEquals(1, success(call(HR, FLOW + "queryPage", companyPage)).required("total").asInt());
        denied(call(HR, "/opening/bindFlow", bind(id, 1, "draft")));
        var edit = new HashMap<>(draft);
        edit.remove("sourceRevisionId");
        edit.put("name", "Hiring revision");
        edit.put("flowRevisionId", id);
        edit.put("expectedVersion", 1);
        rejected(call(MANAGER, FLOW + "save", edit));
        edit.put("requestId", "update");
        assertEquals(2, success(call(MANAGER, FLOW + "save", edit)).required("version").asInt());
        var publish = decision(id, 2, "publish");
        denied(call(HR, FLOW + "publish", publish));
        var results = concurrently(() -> call(MANAGER, FLOW + "publish", publish),
                () -> call(MANAGER, FLOW + "publish", publish));
        assertEquals(success(results.get(0)), success(results.get(1)));
        assertEquals("PUBLISHED", detail(id).required("status").asText());
        assertTrue(detail(id).hasNonNull("publishedAt"));
        edit.put("requestId", "overwrite");
        edit.put("expectedVersion", 3);
        rejected(call(MANAGER, FLOW + "save", edit));
        var options = success(call(HR, FLOW + "queryPage", companyPage));
        assertEquals(2, options.required("total").asInt());
        assertFalse(options.toString().contains("definition"));
        assertTrue(success(call(HR, "/opening/changePreview",
                Map.of("openingId", opening, "flowRevisionId", id, "expectedVersion", 1))).required("allowed").asBoolean());
        var bind = bind(id, 1, "bind");
        denied(call(MANAGER, "/opening/bindFlow", bind));
        var receipt = success(call(HR, "/opening/bindFlow", bind));
        assertEquals(receipt, success(call(HR, "/opening/bindFlow", bind)));
        assertEquals(old, success(register("old")));
        assertEquals(2, success(register("enabled")).required("flowVersion").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE flow_version=1"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE flow_version=1"));
        var retire = decision(id, 3, "retire");
        denied(call(HR, FLOW + "retire", retire));
        rejected(call(MANAGER, FLOW + "retire", retire));
        rejected(call(MANAGER, FLOW + "retire", decision(initial, 1, "legacy")));
        success(call(HR, "/opening/bindFlow", bind(initial, 2, "restore")));
        var retired = success(call(MANAGER, FLOW + "retire", retire));
        assertEquals(retired, success(call(MANAGER, FLOW + "retire", retire)));
        assertEquals("RETIRED", detail(id).required("status").asText());
        denied(call(HR, "/opening/bindFlow", bind(id, 3, "retired")));
        assertEquals(receipt, success(call(HR, "/opening/bindFlow", bind)));
        assertEquals(4, count("SELECT count(*) FROM t_advance_receipt WHERE object_type='FLOW' AND application_id IS NULL AND stage IS NULL"));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> db.update("UPDATE t_advance_receipt SET stage='SCREENING' WHERE object_type='FLOW'"));
        bean(RecruitingApprovalProperties.class).getApprovals().get(0).setConfigActions(List.of());
        denied(call(MANAGER, FLOW + "retire", retire));
        denied(call(MANAGER, FLOW + "publish", publish));
        denied(call(MANAGER, FLOW + "save", draft));
    }

    @Test
    void bindingAndRetirementSerializeAcrossCompanies() throws Exception {
        var copy = draft("other-company");
        copy.put("companyId", north);
        copy.remove("sourceRevisionId");
        long other = success(call(SECOND_MANAGER, FLOW + "save", copy)).required("flowRevisionId").asLong();
        success(call(SECOND_MANAGER, FLOW + "publish", Map.of("companyId", north, "flowRevisionId", other,
                "expectedVersion", 1, "requestId", "other-publish")));
        denied(call(HR, "/opening/bindFlow", bind(other, 1, "foreign")));
        var mine = success(call(MANAGER, FLOW + "save", draft("my-version")));
        long id = mine.required("flowRevisionId").asLong();
        assertEquals(2, mine.required("flowVersion").asInt());
        success(call(MANAGER, FLOW + "publish", decision(id, 1, "publish")));
        var results = concurrently(() -> call(HR, "/opening/bindFlow", bind(id, 1, "bind")),
                () -> call(MANAGER, FLOW + "retire", decision(id, 2, "retire")));
        assertEquals(1, results.stream().filter(r -> r.required("code").asInt() == 0).count());
        assertEquals(0, count("""
                SELECT count(*) FROM t_opening o JOIN t_flow_revision f USING(flow_revision_id)
                WHERE f.status!='PUBLISHED' OR f.company_id!=o.company_id
                """));
    }

    @Test
    void invalidGraphsStayDraftAndExplicitReturnPublishes() throws Exception {
        for (int i = 0; i < 6; i++) {
            ObjectNode copy = graph.deepCopy();
            var nodes = (ArrayNode) copy.required("nodes");
            var edges = (ArrayNode) copy.required("edges");
            switch (i) {
                case 0 -> ((ObjectNode) nodes.required(0)).put("start", false);
                case 1 -> ((ObjectNode) nodes.required(1)).put("key", "SCREENING");
                case 2 -> {
                    nodes.add(((ObjectNode) nodes.required(0).deepCopy()).put("key", "A").put("start", false).put("order", 7));
                    nodes.add(((ObjectNode) nodes.required(0).deepCopy()).put("key", "B").put("start", false).put("order", 8));
                    edges.add(((ObjectNode) edges.required(0).deepCopy()).put("from", "A").put("to", "B"));
                    edges.add(((ObjectNode) edges.required(0).deepCopy()).put("from", "B").put("to", "A"));
                }
                case 3 -> edges.remove(3);
                case 4 -> ((ArrayNode) nodes.required(0).required("capabilities")).add("DRAFT");
                case 5 -> ((ArrayNode) nodes.required(0).required("capabilities")).add("DRAFT").add("ISSUE");
            }
            var save = draft("invalid-" + i);
            save.put("definition", copy);
            long id = success(call(MANAGER, FLOW + "save", save)).required("flowRevisionId").asLong();
            var result = call(MANAGER, FLOW + "publish", decision(id, 1, "check-" + i));
            rejected(result);
            assertFalse(result.required("msg").asText().isBlank());
            assertEquals("DRAFT", detail(id).required("status").asText());
        }
        var reasons = (ArrayNode) graph.required("reasons");
        String reason = "R".repeat(32);
        reasons.addObject().put("code", reason).put("label", "Review").put("needsNote", true);
        var edge = ((ArrayNode) graph.required("edges")).addObject();
        edge.put("from", "INTERVIEW").put("to", "SCREENING").put("action", "RETURN")
                .put("permission", "APPLICATION_RETURN_STAGE").put("reasonRequired", true);
        edge.putArray("roles").add("R04");
        edge.putArray("reasonCodes").add(reason);
        edge.putArray("conditions");
        long id = success(call(MANAGER, FLOW + "save", draft("return"))).required("flowRevisionId").asLong();
        success(call(MANAGER, FLOW + "publish", decision(id, 1, "publish-return")));
        edge.putArray("reasonCodes").add("R".repeat(33));
        rejected(call(MANAGER, FLOW + "save", draft("reason-too-long")));
        edge.putArray("reasonCodes").add(reason);
        edge.put("expression", "unsupported");
        rejected(call(MANAGER, FLOW + "save", draft("unknown-field")));
    }
}
