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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class OpeningClosurePostgresTest extends RecruitingPostgresFixture {
    private static final List<String> ACTIONS = List.of("OPENING_READ", "OPENING_CREATE", "OPENING_CLOSE",
            "OPENING_REOPEN", "OPENING_RESOLVE_DISPOSITION", "APPLICATION_READ", "APPLICATION_REGISTER",
            "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "RESUME_READ", "APPLICATION_ADVANCE", "APPLICATION_WITHDRAW", "APPLICATION_CASE_READ", "APPLICATION_CASE_CREATE",
            "APPLICATION_CASE_DECISION", "OFFER_READ", "OFFER_CREATE", "SALARY_WRITE", "OFFER_ISSUE", "OFFER_RESPOND",
            "OFFER_ARRIVAL");
    private long company, opening, period, owner, successor;

    @BeforeEach
    void prepare() throws Exception {
        db.update("""
                INSERT INTO t_role_menu(role_id,menu_id)
                SELECT 43001,menu_id FROM t_menu WHERE menu_id IN
                    (321,322,323,331,332,341,342,351,352,353,361,362,363,364,365,366,367,368,384,389,390,391,392,395,396,397)
                """);
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (43001,41003),(43001,41004),(43001,41005)");
        startSession(OTHER);
        var main = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, WILDCARD));
        main.setManagerEmployeeIds(List.of(WILDCARD));
        var roles = new java.util.ArrayList<>(ACTIONS);
        roles.add("OPENING_REASSIGN");
        roles.add("OPENING_REASSIGN_DISPOSITION");
        main.setInterviewerEmployeeIds(List.of(OTHER));
        roles.add("INTERVIEW_RESULT");
        main.setActions(roles);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(main));
        company = initialize().required("companyId").asLong();
        owner = assign(HR);
        successor = assign(OTHER);
        assign(WILDCARD);
        opening = success(request(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "West", "location", "West", "ownerEmployeeId", HR, "seatCount", 1,
                "requestId", "job"))).required("openingId").asLong();
        period = db.queryForObject("SELECT period_id FROM t_opening_period WHERE opening_id=?", Long.class, opening);
    }

    @AfterEach
    void cleanup() {
        bean(org.openats.modules.offer.config.OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_opening_disposition", "DELETE FROM t_application_case_event",
                "DELETE FROM t_application_case", "DELETE FROM t_offer_action", "DELETE FROM t_onboarding",
                "DELETE FROM t_offer_response", "DELETE FROM t_offer_issue", "DELETE FROM t_seat_occupation",
                "DELETE FROM t_offer_content", "DELETE FROM t_offer", "DELETE FROM t_interview_receipt",
                "DELETE FROM t_interview_evaluation", "DELETE FROM t_interview_participation",
                "DELETE FROM t_interview", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening");
    }

    private long assign(long actor) throws Exception {
        var request = grant(company, "grant-" + actor);
        request.put("actions", ACTIONS);
        request.put("employeeId", actor);
        request.put("fields", List.of());
        if (actor == WILDCARD) {
            request.put("roleCode", "R03");
            request.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN", "OPENING_REASSIGN_DISPOSITION"));
        }
        return success(send(MANAGER, "grant", request)).required("assignmentId").asLong();
    }

    private JsonNode request(long actor, String path, Map<String, ?> body) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode register(String key) throws Exception {
        return request(HR, "/application/register", Map.of("openingId", opening, "requestId", key,
                "name", "Applicant " + key, "phone", "13911112222", "resumeText", "Material",
                "sourceCode", "UNKNOWN", "intentConfirmed", true, "evidenceRef", "primary",
                "appliedDate", "2025-02-01", "precision", "DATE"));
    }

    private Map<String, Object> key() {
        return new HashMap<>(Map.of("openingId", opening, "periodId", period, "expectedVersion", 1));
    }

    private Map<String, Object> closeForm() throws Exception {
        var body = key();
        body.put("expectedVersion", db.queryForObject("SELECT version FROM t_opening WHERE opening_id=?", Long.class, opening));
        var preview = success(request(HR, "/opening/closePreview", body));
        assertTrue(preview.required("blockers").isEmpty(), preview::toString);
        var selected = new java.util.ArrayList<Map<String, Object>>();
        for (var item : preview.required("items")) {
            var choice = new HashMap<String, Object>(Map.of("objectType", item.required("objectType").asText(),
                    "objectId", item.required("objectId").asLong(), "objectVersion", item.required("objectVersion").asLong(),
                    "objectDigest", item.required("objectDigest").asText()));
            if ("DRAFT".equals(item.required("objectType").asText()))
                choice.putAll(Map.of("decision", "RESOLVED", "resolutionRef", "discard"));
            else choice.putAll(Map.of("decision", "CONTINUE", "handlerAssignmentId",
                    item.required("handlerAssignmentId").asLong()));
            selected.add(choice);
        }
        body.putAll(Map.of("reason", "Close", "requestId", "close", "previewDigest", preview.required("previewDigest").asText(),
                "dispositions", selected));
        return body;
    }

    private JsonNode reopen() throws Exception {
        var form = key();
        form.putAll(Map.of("requestId", "reopen", "reason", "Reopen", "expectedVersion", 2));
        return success(request(HR, "/opening/reopen", form));
    }

    private JsonNode item(long actor) throws Exception {
        return success(request(actor, "/opening/dispositionPage", Map.of("openingId", opening, "pageNum", 1,
                "pageSize", 10, "periodId", period))).required("list").required(0);
    }

    private JsonNode withdraw(long actor, JsonNode row) throws Exception {
        return request(actor, "/application/withdraw", Map.of("applicationId", row.required("applicationId").asLong(),
                "flowVersion", 1, "visitId", row.required("visitId").asLong(), "expectedVersion", 1,
                "requestId", "withdraw", "verifiedAt", Instant.now().minusSeconds(1).toString(), "evidenceRef", "proof"));
    }

    private static void rejected(JsonNode result) { assertNotEquals(0, result.required("code").asInt()); }

    @Test
    void closeAndReopen() throws Exception {
        var old = success(register("old"));
        var form = closeForm();
        var receipt = success(request(HR, "/opening/close", form));
        assertEquals(receipt, success(request(HR, "/opening/close", form)));
        rejected(register("closed"));
        assertNotEquals(period, reopen().required("periodId").asLong());
        var current = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/opening/detail/{id}", opening)));
        assertEquals(2, current.required("periodNo").asInt());
        var first = current.required("periods").required(1);
        assertEquals(1, first.required("periodNo").asInt());
        assertEquals(HR, first.required("closedBy").asLong());
        assertFalse(first.hasNonNull("closedAssignmentId"));
        var restricted = success(perform(WILDCARD, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/opening/detail/{id}", opening)));
        assertFalse(restricted.required("periods").required(1).hasNonNull("closedBy"));
        success(register("new"));
        rejected(request(HR, "/application/advance", Map.of("applicationId", old.required("applicationId").asLong(),
                "flowVersion",old.required("flowVersion").asInt(),"visitId",old.required("visitId").asLong(),
                "expectedVersion", 1, "targetStage", "INTERVIEW", "requestId", "stale", "reason", "Old")));
        assertEquals(2, db.queryForObject("SELECT count(*) FROM t_opening_period", Integer.class));
    }

    @Test
    void fullSnapshotAndDenial() throws Exception {
        denied(request(OTHER, "/opening/closePreview", key()));
        var stale = closeForm();
        for (int i = 0; i < 11; i++) success(register("app" + i));
        rejected(request(HR, "/opening/close", stale));
        var partial = closeForm();
        ((List<?>) partial.get("dispositions")).remove(10);
        rejected(request(HR, "/opening/close", partial));
        var complete = closeForm();
        denied(request(OTHER, "/opening/close", complete));
        success(request(HR, "/opening/close", complete));
        assertEquals(11, db.queryForObject("SELECT count(*) FROM t_opening_disposition", Integer.class));
    }

    @Test
    void continueAndResolve() throws Exception {
        var old = success(register("first"));
        success(request(HR, "/opening/close", closeForm()));
        var action = key();
        action.putAll(Map.of("requestId", "resolve", "reason", "Verified", "resolutionRef", "done",
                "dispositionId", item(HR).required("dispositionId").asLong()));
        rejected(request(HR, "/opening/resolveDisposition", action));
        reopen();
        success(withdraw(HR, old));
        success(request(HR, "/opening/resolveDisposition", action));
        assertEquals("RESOLVED", item(HR).required("status").asText());
    }

    @Test
    void handoffAndRetry() throws Exception {
        var old = success(register("first"));
        success(request(HR, "/opening/close", closeForm()));
        success(request(WILDCARD, "/opening/reassign", Map.of("openingId", opening, "ownerEmployeeId", OTHER,
                "previousAssignmentId", owner, "expectedVersion", 2, "reason", "Change", "requestId", "move")));
        rejected(withdraw(HR, old));
        rejected(withdraw(OTHER, old));
        var action = key();
        action.putAll(Map.of("requestId", "assign", "reason", "Moved", "nextHandlerAssignmentId", successor,
                "dispositionId", item(WILDCARD).required("dispositionId").asLong()));
        denied(request(OTHER, "/opening/reassignDisposition", action));
        var receipt = success(request(WILDCARD, "/opening/reassignDisposition", action));
        assertEquals(receipt, success(request(WILDCARD, "/opening/reassignDisposition", action)));
        success(withdraw(OTHER, old));
        rejected(withdraw(HR, old));
    }
    @Test
    void transferAndCloseRace() throws Exception {
        var row = success(register("first"));
        long target = success(request(OTHER, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Second", "location", "West", "ownerEmployeeId", OTHER, "seatCount", 1,
                "requestId", "other"))).required("openingId").asLong();
        var form = closeForm();
        var proposal = Map.of("sourceApplicationId", row.required("applicationId").asLong(), "sourceVersion", 1,
                "targetOpeningId", target, "targetOpeningVersion", 1, "caseType", "TRANSFER",
                "evidenceRef", "proof", "requestId", "proposal");
        var race = concurrently(() -> request(HR, "/opening/close", form),
                () -> request(HR, "/application/caseCreate", proposal));
        assertEquals(1, race.stream().filter(r -> r.required("code").asInt() == 0).count(), race::toString);
        if (race.get(0).required("code").asInt() == 0) {
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_application_case", Integer.class));
            rejected(request(HR, "/application/caseCreate", proposal));
        } else {
            rejected(request(HR, "/opening/close", form));
            success(request(HR, "/opening/close", closeForm()));
            assertEquals(1, db.queryForObject("SELECT count(*) FROM t_opening_disposition WHERE object_type='CASE'", Integer.class));
        }
    }

    @Test
    void missingSourceFailsClosed() {
        var service = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(
                bean(org.openats.modules.opening.service.ClosureService.class));
        var original = org.springframework.test.util.ReflectionTestUtils.getField(service, "sources");
        try {
            org.springframework.test.util.ReflectionTestUtils.setField(service, "sources", List.of());
            var plan = success(request(HR, "/opening/closePreview", key()));
            assertFalse(plan.required("blockers").isEmpty());
            assertFalse(plan.hasNonNull("previewDigest"));
            var form = key();
            form.putAll(Map.of("requestId", "missing", "previewDigest", "0".repeat(64), "reason", "block", "dispositions", List.of()));
            rejected(request(HR, "/opening/close", form));
        } catch (Exception ex) {
            throw new AssertionError(ex);
        } finally {
            org.springframework.test.util.ReflectionTestUtils.setField(service, "sources", original);
        }
    }

    private long draft(String key) throws Exception {
        var first = success(register(key));
        long id = first.required("applicationId").asLong();
        var meeting = success(request(HR, "/application/advance", Map.of("applicationId", id, "targetStage", "INTERVIEW",
                "flowVersion",first.required("flowVersion").asInt(),"visitId",first.required("visitId").asLong(),
                "expectedVersion", 1, "requestId", "move-" + key, "reason", "Eligible")));
        return success(request(HR, "/offer/create", Map.of("applicationId", id, "expectedVersion", 2,
                "flowVersion",meeting.required("flowVersion").asInt(),"visitId",meeting.required("visitId").asLong(),
                "requestId", "draft-" + key, "amount", "1000.00", "currency", "EUR", "period", "YEAR",
                "seatId", db.queryForObject("SELECT seat_id FROM t_opening_seat", Long.class)))).required("offerId").asLong();
    }

    private JsonNode issue(long offer) throws Exception {
        return request(HR, "/offer/issue", Map.of("offerId", offer, "expectedVersion", 1,
                "contentVersion", 1, "ruleVersion", "v1", "requestId", "issue-" + offer));
    }

    private void enableIssue() {
        var rule = new org.openats.modules.offer.config.OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(WEST);
        rule.setVersion("v1");
        rule.setApprovalMode("EXEMPT");
        rule.setIssueEnabled(true);
        bean(org.openats.modules.offer.config.OfferProperties.class).setRules(List.of(rule));
    }

    @Test
    void oldCommitmentArrivalAndNoVacancy() throws Exception {
        completeOldCommitment();
    }

    private void completeOldCommitment() throws Exception {
        enableIssue();
        long active = draft("active"), unused = draft("unused");
        var sent = success(issue(active));
        success(request(HR, "/opening/close", closeForm()));
        rejected(issue(unused));
        var action = new HashMap<String, Object>(Map.of("offerId", active, "contentVersion", 1,
                "expectedVersion", 2, "occupationId", sent.required("occupationId").asLong(), "requestId", "reply",
                "decision", "ACCEPT", "issueSeq", 1, "respondedAt", sent.required("issuedAt").asText(), "evidence", "verified"));
        success(request(HR, "/offer/respondOffline", action));
        action.remove("decision");
        action.remove("respondedAt");
        action.remove("issueSeq");
        action.put("expectedVersion", 3);
        action.put("requestId", "confirm");
        action.put("onboardingId", db.queryForObject("SELECT onboarding_id FROM t_onboarding", Long.class));
        action.put("actualDate", Instant.parse(sent.required("issuedAt").asText())
                .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        success(request(HR, "/offer/confirmArrival", action));
        assertEquals("FILLED", db.queryForObject("SELECT status FROM t_opening_seat", String.class));
        assertEquals("NONE", db.queryForObject("SELECT full_notice_status FROM t_opening_period", String.class));
        var reopen = key();
        reopen.putAll(Map.of("requestId", "reopen", "reason", "Check",
                "expectedVersion", db.queryForObject("SELECT version FROM t_opening", Long.class)));
        rejected(request(HR, "/opening/reopen", reopen));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_opening_period", Integer.class));
    }
    @Test
    void closeAndIssueRace() throws Exception {
        enableIssue();
        long offer = draft("race");
        var form = closeForm();
        var race = concurrently(() -> request(HR, "/opening/close", form), () -> issue(offer));
        assertEquals(1, race.stream().filter(r -> r.required("code").asInt() == 0).count(), race::toString);
        int sent = race.get(1).required("code").asInt() == 0 ? 1 : 0;
        assertEquals(sent, db.queryForObject("SELECT count(*) FROM t_offer_issue", Integer.class));
        assertEquals(sent, db.queryForObject("SELECT count(*) FROM t_seat_occupation", Integer.class));
        assertEquals(sent, db.queryForObject("SELECT count(*) FROM t_stage_visit WHERE stage='WAIT_RESPONSE'", Integer.class));
        assertEquals(1 - sent, db.queryForObject("SELECT count(*) FROM t_opening_receipt WHERE command='CLOSE'", Integer.class));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL", Integer.class));
        if (sent == 0) {
            reopen();
            rejected(issue(offer));
            var row = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/offer/detail/{id}", offer)));
            assertFalse(row.required("canIssue").asBoolean());
        }
    }

    @Test
    void attendanceInvalidatesClosure() throws Exception {
        var interviewer = grant(company, "interviewer");
        interviewer.put("roleCode", "R09");
        interviewer.put("employeeId", OTHER);
        interviewer.put("actions", List.of("INTERVIEW_RESULT"));
        interviewer.put("fields", List.of());
        success(send(MANAGER, "grant", interviewer));
        var first = success(register("interview"));
        long id = first.required("applicationId").asLong();
        var meeting = success(request(HR, "/application/advance", Map.of("applicationId", id, "targetStage", "INTERVIEW",
                "flowVersion",first.required("flowVersion").asInt(),"visitId",first.required("visitId").asLong(),
                "expectedVersion", 1, "requestId", "move", "reason", "Interview")));
        var scheduled = success(request(HR, "/interview/schedule", Map.of("applicationId", id, "expectedVersion", 2,
                "flowVersion",meeting.required("flowVersion").asInt(),"visitId",meeting.required("visitId").asLong(),
                "requestId", "interview", "interviewerEmployeeId", OTHER, "startLocal", "2025-01-01T10:00:00",
                "endLocal", "2025-01-01T11:00:00", "zoneId", "Asia/Shanghai", "location", "West")));
        long participant = scheduled.required("participationId").asLong();
        var before = closeForm();
        success(request(HR, "/interview/result", Map.of("participationId", participant, "expectedVersion", 1,
                "requestId", "attend", "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", "2025-01-01T02:15:00Z")));
        rejected(request(HR, "/opening/close", before));
        var after = closeForm();
        assertEquals(((List<?>) before.get("dispositions")).size(), ((List<?>) after.get("dispositions")).size());
        assertNotEquals(before.get("previewDigest"), after.get("previewDigest"));
        success(request(OTHER, "/interview/result", Map.of("participationId", participant, "expectedVersion", 2,
                "requestId", "evaluate", "operation", "EVALUATION", "score",4,"conclusion", "Review")));
        rejected(request(HR, "/opening/close", after));
        success(request(HR, "/opening/close", closeForm()));
    }

    @Test
    void resolveOnlyScope() throws Exception {
        var old = success(register("handoff"));
        success(request(HR, "/opening/close", closeForm()));
        success(request(WILDCARD, "/opening/reassign", Map.of("openingId", opening, "ownerEmployeeId", OTHER,
                "previousAssignmentId", owner, "expectedVersion", 2, "reason", "Change", "requestId", "move")));
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().filter(a -> !"OPENING_CLOSE".equals(a)).sorted().toList()), successor);
        var query = Map.of("openingId", opening, "pageNum", 1, "pageSize", 10);
        var hidden = success(request(OTHER, "/opening/dispositionPage", query));
        assertEquals(0, hidden.required("total").asInt());
        assertTrue(hidden.required("list").isEmpty());
        var item = item(WILDCARD);
        var unassigned = key();
        unassigned.putAll(Map.of("requestId", "not-mine", "reason", "Unknown", "resolutionRef", "unchecked",
                "dispositionId", item.required("dispositionId").asLong()));
        denied(request(OTHER, "/opening/resolveDisposition", unassigned));
        var board = Map.of("openingId", opening, "pageNum", 1, "pageSize", 10, "flowVersion", 1, "stage", "SCREENING");
        var before = success(request(OTHER, "/application/queryPage", board)).required("list").required(0);
        assertTrue(before.required("closedPeriod").asBoolean());
        assertFalse(before.required("allowedActions").toString().contains("APPLICATION_WITHDRAW"));
        var action = key();
        action.putAll(Map.of("requestId", "transfer", "reason", "Handoff", "nextHandlerAssignmentId", successor,
                "dispositionId", item.required("dispositionId").asLong()));
        success(request(WILDCARD, "/opening/reassignDisposition", action));
        assertEquals(1, success(request(OTHER, "/opening/dispositionPage", query)).required("total").asInt());
        denied(request(HR, "/opening/dispositionPage", query));
        var after = success(request(OTHER, "/application/queryPage", board)).required("list").required(0);
        assertTrue(after.required("allowedActions").toString().contains("APPLICATION_WITHDRAW"));
        success(withdraw(OTHER, old));
        assertTrue(item(OTHER).required("canResolve").asBoolean());
    }

    @Test
    void knownArrivalCutoff() throws Exception {
        completeOldCommitment();
        // Re-date just the isolated synthetic milestones to replay an historical reporting cut-off.
        long id = db.queryForObject("SELECT application_id FROM t_offer WHERE status='ACCEPTED'", Long.class);
        long offer = db.queryForObject("SELECT offer_id FROM t_offer WHERE status='ACCEPTED'", Long.class);
        db.update("UPDATE t_application SET applied_date='2025-01-31', accepted_at='2025-02-02 10:00:00+08' WHERE application_id=?", id);
        db.update("UPDATE t_offer_response SET responded_at='2025-02-08 12:00:00+08',recorded_at='2025-02-08 13:00:00+08' WHERE offer_id=?", offer);
        db.update("UPDATE t_onboarding SET actual_date='2025-03-01',verified_at='2025-03-03 10:00:00+08' WHERE offer_id=?", offer);
        denied(perform(OTHER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/{id}", id)));
        denied(perform(OTHER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/offer/detail/{id}", offer)));
        var app = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/{id}", id)));
        var terms = success(perform(HR, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/offer/detail/{id}", offer)));
        var zone = java.time.ZoneId.of("Asia/Shanghai");
        var apply = java.time.LocalDate.parse(app.required("appliedDate").asText());
        var accepted = Instant.parse(app.required("acceptedAt").asText()).atZone(zone).toLocalDate();
        var reply = Instant.parse(terms.required("respondedAt").asText()).atZone(zone).toLocalDate();
        assertEquals("DATE", app.required("precision").asText());
        assertFalse(app.hasNonNull("appliedAt"));
        assertEquals(8, java.time.temporal.ChronoUnit.DAYS.between(apply, reply));
        assertEquals(6, java.time.temporal.ChronoUnit.DAYS.between(accepted, reply));
        var verified = Instant.parse(terms.required("verifiedAt").asText());
        var arrival = java.time.LocalDate.parse(terms.required("actualDate").asText());
        var cutoffs = List.of("2025-03-02", "2025-03-03").stream().map(java.time.LocalDate::parse)
                .map(day -> day.plusDays(1).atStartOfDay(zone).toInstant()).toList();
        assertEquals(List.of(0, 1), cutoffs.stream().map(at -> verified.isBefore(at) ? 1 : 0).toList());
        assertEquals(java.time.LocalDate.of(2025, 3, 1), arrival);
    }
    @Test
    void rollbackAfterCloseReceipt() throws Exception {
        success(register("rollback"));
        var body = closeForm();
        db.execute("ALTER TABLE t_opening_receipt ADD CONSTRAINT fixture_fail_close CHECK (command <> 'CLOSE') NOT VALID");
        try {
            var result = request(HR, "/opening/close", body);
            rejected(result);
            assertFalse(result.toString().contains("fixture_fail_close"));
            assertEquals("ACCEPTING", db.queryForObject("SELECT intake_status FROM t_opening", String.class));
            assertEquals(1L, db.queryForObject("SELECT version FROM t_opening", Long.class));
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_opening_disposition", Integer.class));
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_opening_period WHERE closed_at IS NOT NULL", Integer.class));
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_opening_receipt WHERE command='CLOSE'", Integer.class));
        } finally {
            db.execute("ALTER TABLE t_opening_receipt DROP CONSTRAINT fixture_fail_close");
        }
        var receipt = success(request(HR, "/opening/close", body));
        assertEquals(receipt, success(request(HR, "/opening/close", body)));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_opening_disposition", Integer.class));
    }
}
