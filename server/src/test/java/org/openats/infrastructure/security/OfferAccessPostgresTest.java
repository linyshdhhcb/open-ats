package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T07–T09. Draft, issue, offline decisions, disposition and salary grants are independent. */
class OfferAccessPostgresTest extends RecruitingPostgresFixture {
    private static final List<String> ACTIONS = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "OFFER_CREATE", "OFFER_READ", "SALARY_WRITE", "OFFER_ISSUE",
            "OPENING_FREEZE_SEAT", "OPENING_UNFREEZE_SEAT", "OPENING_CLOSE",
            "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
    private static final String AMOUNT = "9876543210.12";
    private long company;
    private long opening;
    private long application;
    private long seat;
    private JsonNode owner;
    private long backupAssignment;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43007,'Draft','draft')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43007,323),(43007,387),(43007,388),(43007,389),(43007,369),(43007,370),(43007,321),(43007,322),(43007,331),(43007,332),(43007,341),(43007,342),
                (43007,361),(43007,362),(43007,363),(43007,364),(43007,365),(43007,366),(43007,367),(43007,368)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43007,41003),(43007,41004),(43007,41007),(43007,41008)
                """);
        startSession(BACKUP);
        startSession(OTHER);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, BACKUP, OTHER));
        approved.setManagerEmployeeIds(List.of(OTHER));
        var actions = new java.util.ArrayList<>(ACTIONS);
        actions.add("OFFER_REASSIGN");
        actions.add("OPENING_REASSIGN");
        approved.setActions(actions);
        approved.setFields(List.of("SALARY"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER))));
        company = initialize().required("companyId").asLong();
        owner = assign(HR);
        backupAssignment = assign(BACKUP).required("assignmentId").asLong();
        var job = job("opening");
        opening = job.required("openingId").asLong();
        seat = job.required("seatIds").required(0).asLong();
        application = register("candidate");
        advance(application, "move");
    }

    private void advance(long id, String key) throws Exception {
        success(submit(HR, "/application/advance", Map.of("applicationId", id, "requestId", key,
                "expectedVersion", 1, "targetStage", "INTERVIEW")));
    }

    @AfterEach
    void cleanOffers() {
        bean(OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_referral_reward","DELETE FROM t_referral_decision","DELETE FROM t_referral",
                "DELETE FROM t_opening_publication","UPDATE t_opening SET jd_revision_no=NULL","DELETE FROM t_opening_jd_revision",
                "DELETE FROM t_offer_action", "DELETE FROM t_onboarding", "DELETE FROM t_offer_response", "DELETE FROM t_portal_access",
                "DELETE FROM t_offer_issue", "DELETE FROM t_seat_occupation",
                "DELETE FROM t_offer_content", "DELETE FROM t_offer", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat_freeze", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43007", "DELETE FROM t_role_menu WHERE role_id=43007",
                "DELETE FROM t_role WHERE role_id=43007");
    }

    private JsonNode assign(long employee) throws Exception {
        var grant = grant(company, "grant-" + employee);
        grant.put("employeeId", employee);
        grant.put("actions", ACTIONS);
        grant.put("fields", List.of("SALARY"));
        return success(send(MANAGER, "grant", grant));
    }

    private JsonNode submit(long actor, String path, Map<String, ?> body) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode job(String key) throws Exception {
        return job(key, 1);
    }

    private JsonNode job(String key, int seats) throws Exception {
        return success(submit(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "Initial", "ownerEmployeeId", HR, "seatCount", seats,
                "targetDate", "2035-03-10", "requestId", key)));
    }

    private long register(String key) throws Exception {
        return register(key, opening);
    }

    private long register(String key, long job) throws Exception {
        var form = Map.of("openingId", job, "requestId", key, "name", "Fixture Candidate",
                "email", key + "@example.invalid", "resumeText", "Private applicant text", "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "intent", "appliedDate", "2025-01-02", "precision", "DATE");
        return success(submit(HR, "/application/register", form)).required("applicationId").asLong();
    }

    private Map<String, Object> draft(String key) {
        return new HashMap<>(Map.of("applicationId", application, "expectedVersion", 2, "seatId", seat,
                "amount", AMOUNT, "currency", "EUR", "period", "YEAR", "agreedDate", "2035-03-12", "requestId", key));
    }

    private JsonNode save(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/create", form);
    }

    private JsonNode detail(long actor, long id) throws Exception {
        return perform(actor, get("/offer/detail/{id}", id));
    }

    private JsonNode page(long actor, long scope) throws Exception {
        return submit(actor, "/offer/queryPage", Map.of("companyId", scope, "pageNum", 1, "pageSize", 10));
    }

    private void hidden(JsonNode reply) {
        assertTrue(reply.findValues("amount").isEmpty());
        assertFalse(reply.toString().contains(AMOUNT));
    }

    private void rejected(JsonNode reply) {
        assertNotEquals(0, reply.required("code").asInt());
        hidden(reply);
    }

    private void counts(int drafts) {
        assertEquals(drafts, count("SELECT count(*) FROM t_offer"));
        assertEquals(drafts, count("SELECT count(*) FROM t_offer_content"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_seat WHERE status <> 'OPEN'"));
        assertEquals("INTERVIEW", db.queryForObject(
                "SELECT stage FROM t_application WHERE application_id=?", String.class, application));
    }

    private JsonNode inventory(long job) throws Exception {
        var row = success(perform(HR, get("/opening/detail/{id}", job)));
        assertEquals(row.required("effectiveCount").asInt(), row.required("idleCount").asInt()
                + row.required("waitingResponseCount").asInt() + row.required("pendingArrivalCount").asInt()
                + row.required("pendingReleaseCount").asInt() + row.required("arrivedCount").asInt());
        return row;
    }

    private Map<String, Object> freeze(JsonNode job, int index, String request) {
        var item = job.required("seats").required(index);
        var form = new HashMap<String, Object>(Map.of("openingId", job.required("openingId").asLong(),
                "seatId", item.required("seatId").asLong(), "periodId", job.required("periodId").asLong(),
                "expectedVersion", job.required("version").asLong(), "expectedSeatVersion", item.required("version").asLong(),
                "reason", "Budget check", "requestId", request));
        if (item.hasNonNull("freezeId")) form.put("freezeId", item.required("freezeId").asLong());
        return form;
    }

    @Test
    void takeoverRejectsFormerOwnerAndStaleSeatVersion() throws Exception {
        var supervisor = grant(company, "handoff-authority");
        supervisor.put("employeeId", OTHER);
        supervisor.put("roleCode", "R03");
        supervisor.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN"));
        supervisor.put("fields", List.of());
        success(send(MANAGER, "grant", supervisor));
        var form = freeze(inventory(opening), 0, "hold");
        var frozen = success(submit(HR, "/opening/freezeSeat", form));
        var unfreeze = freeze(inventory(opening), 0, "release");
        var change = Map.of("openingId", opening, "expectedVersion", frozen.required("version").asLong(),
                "requestId", "handoff", "reason", "New team", "previousAssignmentId", owner.required("assignmentId").asLong(),
                "ownerEmployeeId", BACKUP);
        var moved = success(submit(OTHER, "/opening/reassign", change));
        denied(submit(HR, "/opening/freezeSeat", form));
        denied(submit(HR, "/opening/unfreezeSeat", unfreeze));
        rejected(submit(BACKUP, "/opening/unfreezeSeat", unfreeze));
        unfreeze.put("expectedVersion", moved.required("version").asLong());
        rejected(submit(BACKUP, "/opening/unfreezeSeat", unfreeze));
        var current = success(perform(BACKUP, get("/opening/detail/{id}", opening)));
        success(submit(BACKUP, "/opening/unfreezeSeat", freeze(current, 0, "current")));
        var cleared = success(perform(BACKUP, get("/opening/detail/{id}", opening)))
                .required("seats").required(0).required("freezes").required(0);
        assertEquals(BACKUP, cleared.required("endedBy").asLong());
        assertFalse(cleared.hasNonNull("endedAssignmentId"));
        var limited = success(perform(OTHER, get("/opening/detail/{id}", opening)))
                .required("seats").required(0).required("freezes").required(0);
        assertFalse(limited.hasNonNull("endedBy"));
        assertFalse(limited.hasNonNull("unfreezeReason"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void freezeAndIssueRace(boolean issueFirst) throws Exception {
        allowIssue();
        var post = command("race", application, seat);
        var hold = freeze(inventory(opening), 0, "hold");
        denied(submit(BACKUP, "/opening/freezeSeat", hold));
        denied(submit(SECOND_MANAGER, "/opening/freezeSeat", hold));
        Callable<JsonNode> sending = () -> issue(post);
        Callable<JsonNode> freezing = () -> submit(HR, "/opening/freezeSeat", hold);
        var loser = issueFirst ? orderedRace(sending, freezing) : orderedRace(freezing, sending);
        rejected(loser);
        if (issueFirst) {
            success(sending.call());
            success(submit(HR, "/opening/freezeSeat", freeze(inventory(opening), 0, "after-issue")));
            assertEquals(1, inventory(opening).required("waitingResponseCount").asInt());
            assertEquals(1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL"));
        } else {
            var result = success(freezing.call());
            assertEquals(result, success(submit(HR, "/opening/freezeSeat", hold)));
            assertEquals(0, count("SELECT count(*) FROM t_seat_occupation"));
            assertFalse(success(detail(HR, ((Number) post.get("offerId")).longValue())).required("canIssue").asBoolean());
            rejected(save(draft("blocked")));
        }
        var frozen = inventory(opening);
        assertEquals(0, frozen.required("availableCount").asInt());
        assertEquals(1, frozen.required("frozenCount").asInt());
        assertEquals("NONE", frozen.required("fullNoticeStatus").asText());
        register("zero-capacity");
        var unfreeze = freeze(frozen, 0, "unfreeze");
        denied(submit(BACKUP, "/opening/unfreezeSeat", unfreeze));
        var freed = success(submit(HR, "/opening/unfreezeSeat", unfreeze));
        var next = freeze(inventory(opening), 0, "again");
        var changed = success(submit(HR, "/opening/freezeSeat", next));
        assertEquals(freed, success(submit(HR, "/opening/unfreezeSeat", unfreeze)));
        var wrong = freeze(inventory(opening), 0, "stale");
        wrong.put("freezeId", unfreeze.get("freezeId"));
        rejected(submit(HR, "/opening/unfreezeSeat", wrong));
        var latest = inventory(opening).required("seats").required(0);
        assertEquals(changed.required("resultId"), latest.required("freezeId"));
        assertEquals(2, latest.required("freezes").size());
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat_freeze WHERE ended_at IS NULL"));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OPENING_FREEZE_SEAT")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong());
        denied(submit(HR, "/opening/freezeSeat", next));
    }

    @Test
    void capacityGroupsAndNotice() throws Exception {
        var first = issued("refusal");
        success(respond(reply(first, "REJECT")));
        var refused = success(detail(HR, first.required("offerId").asLong()));
        assertEquals(1, inventory(opening).required("pendingReleaseCount").asInt());
        success(submit(HR, "/offer/confirmRelease", release(first, refused)));
        assertEquals(1, inventory(opening).required("availableCount").asInt());
        long replacement = register("replacement");
        advance(replacement, "move-replacement");
        var sent = success(issue(command("sent", replacement, seat)));
        success(submit(HR, "/opening/freezeSeat", freeze(inventory(opening), 0, "keep-commitment")));
        success(respond(reply(sent, "ACCEPT")));
        var accepted = success(detail(HR, sent.required("offerId").asLong()));
        var body = arrival(sent, accepted);
        var receipt = success(submit(HR, "/offer/confirmArrival", body));
        assertEquals(receipt, success(submit(HR, "/offer/confirmArrival", body)));
        var full = inventory(opening);
        assertEquals("PENDING", full.required("fullNoticeStatus").asText());
        assertEquals("ACCEPTING", full.required("intakeStatus").asText());
        assertEquals(1, full.required("arrivedCount").asInt());
        assertEquals(1, full.required("frozenCount").asInt());
        assertEquals(accepted.required("onboardingId"), full.required("fullFactId"));
        assertEquals(full.required("fullNotifiedAt"), inventory(opening).required("fullNotifiedAt"));
        assertEquals(2, count("SELECT count(*) FROM t_offer_issue"));
        assertEquals(1, count("SELECT count(*) FROM t_offer_response WHERE decision='ACCEPT'"));
        assertEquals(1, count("SELECT count(*) FROM t_onboarding WHERE actual_date IS NOT NULL"));
        var ack = new HashMap<String, Object>(Map.of("openingId", opening, "periodId", full.required("periodId").asLong(),
                "expectedVersion", full.required("version").asLong(), "fullFactId", full.required("fullFactId").asLong(),
                "requestId", "ack"));
        denied(submit(BACKUP, "/opening/ackFullNotice", ack));
        var stale = new HashMap<>(ack);
        stale.put("fullFactId", 888888L);
        rejected(submit(HR, "/opening/ackFullNotice", stale));
        db.update("UPDATE t_opening_seat SET status='OCCUPIED' WHERE seat_id=?", seat);
        assertEquals("INVALID", inventory(opening).required("fullNoticeStatus").asText());
        rejected(submit(HR, "/opening/ackFullNotice", ack));
        db.update("UPDATE t_opening_seat SET status='FILLED' WHERE seat_id=?", seat);
        var handled = success(submit(HR, "/opening/ackFullNotice", ack));
        assertEquals(handled, success(submit(HR, "/opening/ackFullNotice", ack)));
        assertEquals("HANDLED", inventory(opening).required("fullNoticeStatus").asText());
        assertEquals(receipt, success(submit(HR, "/offer/confirmArrival", body)));
        assertEquals("HANDLED", inventory(opening).required("fullNoticeStatus").asText());
        success(submit(HR, "/opening/unfreezeSeat", freeze(inventory(opening), 0, "filled-unfreeze")));
        assertEquals(0, inventory(opening).required("availableCount").asInt());
        assertEquals("ACCEPTING", inventory(opening).required("intakeStatus").asText());
        assertEquals(1, count("SELECT count(*) FROM t_opening_receipt WHERE command='ACK_FULL_NOTICE'"));
    }

    @Test
    void mixedFrozenAndInconsistentSeats() throws Exception {
        allowIssue();
        var job = job("three", 3);
        long id = job.required("openingId").asLong();
        for (int i = 0; i < 2; i++) {
            long candidate = register("applicant" + i, id);
            advance(candidate, "move-" + i);
            var sent = success(issue(command("sent-" + i, candidate, job.required("seatIds").required(i).asLong())));
            var accepted = reply(sent, "ACCEPT");
            accepted.put("requestId", "accepted-" + i);
            success(respond(accepted));
            if (i == 0) {
                var view = success(detail(HR, sent.required("offerId").asLong()));
                success(submit(HR, "/offer/confirmArrival", arrival(sent, view)));
            }
        }
        var row = inventory(id);
        rejected(submit(HR, "/opening/freezeSeat", freeze(row, 0, "filled")));
        success(submit(HR, "/opening/freezeSeat", freeze(row, 2, "freeze-last")));
        var mixed = inventory(id);
        assertEquals(1, mixed.required("arrivedCount").asInt());
        assertEquals(1, mixed.required("pendingArrivalCount").asInt());
        assertEquals(1, mixed.required("idleCount").asInt());
        assertEquals(0, mixed.required("availableCount").asInt());
        assertEquals("NONE", mixed.required("fullNoticeStatus").asText());
        db.update("UPDATE t_opening_seat SET status='FILLED' WHERE seat_id=?", seat);
        var inconsistent = inventory(opening);
        assertTrue(inconsistent.required("seats").required(0).required("anomaly").asBoolean());
        assertEquals(1, inconsistent.required("pendingReleaseCount").asInt());
        assertEquals("NONE", inconsistent.required("fullNoticeStatus").asText());
        db.update("DELETE FROM t_opening_seat WHERE opening_id=?", opening);
        assertEquals(0, inventory(opening).required("effectiveCount").asInt());
        assertEquals("NONE", inventory(opening).required("fullNoticeStatus").asText());
    }

    @Test
    void originalQuoteAndIndependentDates() throws Exception {
        var receipt = success(save(draft("agreed")));
        hidden(receipt);
        assertEquals(1, receipt.required("version").asInt());
        assertEquals(1, receipt.required("contentVersion").asInt());
        var detail = success(detail(HR, receipt.required("offerId").asLong()));
        assertEquals("DRAFT", detail.required("status").asText());
        assertEquals("EUR", detail.required("currency").asText());
        assertEquals("YEAR", detail.required("period").asText());
        assertTrue(detail.required("amount").isTextual());
        assertEquals(AMOUNT, detail.required("amount").asText());
        assertEquals("2035-03-12", detail.required("agreedDate").asText());
        var form = draft("no-date");
        form.remove("agreedDate");
        form.put("period", "MONTH");
        var second = success(save(form)).required("offerId").asLong();
        assertFalse(success(detail(HR, second)).hasNonNull("agreedDate"));
        assertEquals(1, count("SELECT count(*) FROM t_offer_content WHERE agreed_date IS NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE target_date=DATE '2035-03-10'"));
        assertEquals(2, success(page(HR, company)).required("total").asInt());
        counts(2);
    }

    @Test
    void fieldRemovalRechecksReadsAndReplay() throws Exception {
        var form = draft("retry");
        var receipt = success(save(form));
        var id = receipt.required("offerId").asLong();
        var row = success(page(HR, company)).required("list").required(0);
        assertEquals(AMOUNT, row.required("amount").asText());
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?",
                owner.required("assignmentId").asLong()));
        hidden(success(page(HR, company)));
        hidden(success(detail(HR, id)));
        var replay = success(save(form));
        hidden(replay);
        assertEquals(receipt, replay);
        hidden(success(save(draft("write-only"))));
        counts(2);
        success(send(MANAGER, "revoke", revoke(owner, "stop")));
        denied(detail(HR, id));
        denied(page(HR, company));
        denied(save(form));
        counts(2);
    }

    @Test
    void scopeAndWriteRights() throws Exception {
        long north = initializeNorth();
        var id = success(save(draft("first"))).required("offerId").asLong();
        denied(page(HR, north));
        denied(page(SECOND_MANAGER, company));
        for (var actor : List.of(SECOND_MANAGER, BACKUP)) {
            denied(detail(actor, id));
            denied(submit(actor, "/offer/create", draft("other")));
        }
        assertEquals(0, success(page(BACKUP, company)).required("total").asInt());
        for (String remove : List.of("OFFER_CREATE", "SALARY_WRITE")) {
            var allowed = ACTIONS.stream().filter(a -> !a.equals(remove)).sorted().toList();
            assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                    String.join(",", allowed), owner.required("assignmentId").asLong()));
            assertEquals(AMOUNT, success(detail(HR, id)).required("amount").asText());
            denied(save(draft("without-" + remove)));
        }
        counts(1);
    }

    private OfferProperties.Rule rule(long department, String version) {
        var rule = new OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(department);
        rule.setVersion(version);
        return rule;
    }

    @Test
    void previewUsesCurrentRulesAndOriginalTerms() throws Exception {
        var id = success(save(draft("preview"))).required("offerId").asLong();
        var properties = bean(OfferProperties.class);
        var applicable = rule(WEST, "review-1");
        var other = rule(EAST, "other");
        for (var rules : List.of(List.of(other), List.of(applicable, rule(WEST, "review-2")))) {
            properties.setRules(rules);
            var view = success(detail(HR, id));
            assertFalse(view.required("ruleMatched").asBoolean());
            assertFalse(view.hasNonNull("ruleVersion"));
        }
        properties.setRules(List.of(other, applicable));
        var original = success(detail(HR, id));
        assertTrue(original.required("ruleMatched").asBoolean());
        assertEquals("review-1", original.required("ruleVersion").asText());
        assertFalse(original.required("termsChanged").asBoolean());
        assertEquals(1, db.update("UPDATE t_opening SET location='Updated' WHERE opening_id=?", opening));
        var changed = success(detail(HR, id));
        assertEquals("Initial", changed.required("location").asText());
        assertTrue(changed.required("termsChanged").asBoolean());
        assertFalse(changed.required("ruleMatched").asBoolean());
        assertFalse(changed.hasNonNull("ruleVersion"));
        assertEquals(1, db.update("UPDATE t_opening SET location='Initial' WHERE opening_id=?", opening));
        assertEquals(1, db.update("UPDATE t_department SET department_name='Renamed' WHERE department_id=?", WEST));
        var row = success(page(HR, company)).required("list").required(0);
        assertEquals("West", row.required("departmentName").asText());
        assertTrue(row.required("termsChanged").asBoolean());
        assertFalse(row.required("ruleMatched").asBoolean());
        counts(1);
    }

    @Test
    void invalidInputsLeaveNoDraft() throws Exception {
        var form = draft("invalid");
        for (String invalid : List.of("0", "-1", "3.001", "1e5", "10000000000")) {
            form.put("amount", invalid);
            rejected(save(form));
        }
        var invalidFields = Map.of("currency", "ZZZ", "period", "DAY", "expectedVersion", 1,
                "seatId", job("other").required("seatIds").required(0).asLong());
        for (var field : invalidFields.entrySet()) {
            var request = draft("invalid");
            request.put(field.getKey(), field.getValue());
            rejected(save(request));
        }
        var early = draft("early");
        early.put("applicationId", register("screening"));
        early.put("expectedVersion", 1);
        rejected(save(early));
        counts(0);
    }

    @Test
    void concurrentRetriesKeepOneVersion() throws Exception {
        var form = draft("duplicate");
        var replies = concurrently(() -> save(form), () -> save(form));
        assertEquals(success(replies.get(0)), success(replies.get(1)));
        form.put("amount", "12.34");
        rejected(save(form));
        counts(1);
    }

    @Test
    void contentFailureRollsBack() throws Exception {
        db.execute("ALTER TABLE t_offer_content ADD CONSTRAINT fixture_no_quote CHECK (currency <> 'EUR')");
        try {
            rejected(save(draft("rollback")));
            counts(0);
        } finally {
            db.execute("ALTER TABLE t_offer_content DROP CONSTRAINT fixture_no_quote");
        }
        success(save(draft("rollback")));
        counts(1);
    }

    private void allowIssue() {
        var active = rule(WEST, "v1");
        active.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(active));
    }

    private Map<String, Object> command(String key, long applicant, long targetSeat) throws Exception {
        var form = draft("draft-" + key);
        form.put("applicationId", applicant);
        form.put("seatId", targetSeat);
        long id = success(save(form)).required("offerId").asLong();
        return new HashMap<>(Map.of("offerId", id, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "issue-" + key));
    }

    private JsonNode issue(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/issue", form);
    }

    private void facts(int issued, int drafts) {
        assertEquals(issued, count("SELECT count(*) FROM t_offer_issue"));
        assertEquals(issued, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL"));
        assertEquals(issued, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        assertEquals(issued, count("SELECT count(*) FROM t_offer WHERE status='ISSUED' AND version=2"));
        assertEquals(drafts, count("SELECT count(*) FROM t_offer WHERE status='DRAFT' AND version=1"));
        assertEquals(issued, count("SELECT count(*) FROM t_application WHERE stage='WAIT_RESPONSE' AND version=3"));
        assertEquals(issued, count("""
                SELECT count(*) FROM t_offer_issue i
                JOIN t_offer o USING(offer_id)
                JOIN t_seat_occupation h ON h.occupation_id=i.occupation_id AND h.offer_id=o.offer_id
                    AND h.seat_id=o.seat_id AND h.content_version=i.content_version
                JOIN t_application a ON a.application_id=o.application_id AND a.application_id=i.application_id
                JOIN t_stage_visit v ON v.application_id=a.application_id AND v.stage=a.stage
                JOIN t_stage_visit p ON p.application_id=a.application_id AND p.next_stage=v.stage
                WHERE i.content_version=1 AND i.issued_by=41003 AND i.issued_at IS NOT NULL
                  AND a.stage='WAIT_RESPONSE' AND v.previous_stage='INTERVIEW' AND v.exited_at IS NULL
                  AND p.stage='INTERVIEW' AND p.exited_at IS NOT NULL
                """));
    }

    private void contest(Map<String, Object> first, Map<String, Object> second) throws Exception {
        for (var command : List.of(first, second)) {
            var view = success(detail(HR, (Long) command.get("offerId")));
            assertTrue(view.required("canIssue").asBoolean());
        }
        var replies = concurrently(() -> issue(first), () -> issue(second));
        int winner = replies.get(0).required("code").asInt() == 0 ? 0 : 1;
        var accepted = success(replies.get(winner));
        hidden(accepted);
        rejected(replies.get(1 - winner));
        assertEquals(accepted, success(issue(winner == 0 ? first : second)));
        facts(1, 1);
    }

    @Test
    void independentOwnerCanIssueSameSeat() throws Exception {
        allowIssue();
        // Independent initial state with a different sole owner, preserving the original application.
        assertEquals(1, db.update("UPDATE t_opening SET owner_employee_id=?,owner_assignment_id=? WHERE opening_id=?",
                BACKUP, backupAssignment, opening));
        assertEquals(1, db.update("UPDATE t_opening_seat SET owner_employee_id=?,owner_assignment_id=? WHERE seat_id=?",
                BACKUP, backupAssignment, seat));
        var form = draft("alternate");
        denied(save(form));
        long id = success(submit(BACKUP, "/offer/create", form)).required("offerId").asLong();
        var request = Map.of("offerId", id, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "alternate-issue");
        denied(issue(request));
        success(submit(BACKUP, "/offer/issue", request));
        assertEquals(BACKUP, db.queryForObject("SELECT issued_by FROM t_offer_issue", Long.class).longValue());
        assertEquals(seat, db.queryForObject("SELECT seat_id FROM t_seat_occupation", Long.class).longValue());
        assertEquals(0, count("SELECT count(*) FROM t_onboarding"));
    }

    @Test
    void issueCompetingApplications() throws Exception {
        allowIssue();
        long other = register("competitor");
        advance(other, "move-competitor");
        contest(command("a", application, seat), command("b", other, seat));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE stage='INTERVIEW' AND version=2"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE stage='INTERVIEW' AND exited_at IS NULL"));
    }

    @Test
    void issueCompetingSeats() throws Exception {
        allowIssue();
        var pair = job("pair", 2);
        long id = register("two-seats", pair.required("openingId").asLong());
        advance(id, "move-pair");
        var seats = pair.required("seatIds");
        contest(command("first", id, seats.required(0).asLong()), command("second", id, seats.required(1).asLong()));
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_opening_seat WHERE opening_id=? AND status='OPEN'",
                Integer.class, pair.required("openingId").asLong()));
    }

    @Test
    void issueIndependentOpenings() throws Exception {
        allowIssue();
        var second = job("second");
        long id = register("another-job", second.required("openingId").asLong());
        // T04 does not expose cross-opening reuse. Model two authorized applications for one candidate.
        var resume = db.queryForObject("""
                INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,resume_text,created_by)
                SELECT r.company_id,r.candidate_id,2,r.name,r.email,r.resume_text,r.created_by FROM t_resume r
                JOIN t_application a USING(resume_id) WHERE a.application_id=? RETURNING resume_id
                """, Long.class, application);
        assertEquals(1, db.update("""
                UPDATE t_application SET candidate_id=(SELECT candidate_id FROM t_application WHERE application_id=?),
                    resume_id=? WHERE application_id=?
                """, application, resume, id));
        advance(id, "move-other");
        var first = command("one", application, seat);
        var other = command("two", id, second.required("seatIds").required(0).asLong());
        var replies = concurrently(() -> issue(first), () -> issue(other));
        success(replies.get(0));
        success(replies.get(1));
        facts(2, 0);
        assertEquals(1, count("SELECT count(DISTINCT candidate_id) FROM t_application WHERE stage='WAIT_RESPONSE'"));
    }

    @Test
    void issueRetriesAndHistory() throws Exception {
        allowIssue();
        var form = command("retry", application, seat);
        long id = (Long) form.get("offerId");
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?",
                owner.required("assignmentId").asLong()));
        var replies = concurrently(() -> issue(form), () -> issue(form));
        var receipt = success(replies.get(0));
        assertEquals(receipt, success(replies.get(1)));
        assertEquals(id, receipt.required("offerId").asLong());
        assertEquals(2, receipt.required("version").asLong());
        assertEquals(1, receipt.required("contentVersion").asLong());
        assertTrue(receipt.required("occupationId").asLong() > 0);
        assertTrue(receipt.hasNonNull("issuedAt"));
        hidden(receipt);
        bean(OfferProperties.class).setRules(List.of());
        assertEquals(1, db.update("UPDATE t_department SET department_name='Renamed' WHERE department_id=?", WEST));
        assertEquals(1, db.update("UPDATE t_opening SET location='Moved' WHERE opening_id=?", opening));
        var history = success(detail(HR, id));
        assertFalse(history.required("canIssue").asBoolean());
        assertEquals("ISSUED", history.required("status").asText());
        assertEquals("West", history.required("departmentName").asText());
        assertEquals("Initial", history.required("location").asText());
        assertEquals("v1", history.required("ruleVersion").asText());
        assertEquals(receipt.required("occupationId"), history.required("occupationId"));
        hidden(history);
        hidden(success(page(HR, company)));
        assertEquals(receipt, success(issue(form)));
        form.put("ruleVersion", "v2");
        rejected(issue(form));
        form.put("ruleVersion", "v1");
        form.put("requestId", "other");
        rejected(issue(form));
        success(send(MANAGER, "revoke", revoke(owner, "late-revoke")));
        form.put("requestId", "issue-retry");
        denied(issue(form));
        facts(1, 0);
    }

    @Test
    void issueRequiresCurrentAuthority() throws Exception {
        allowIssue();
        var form = command("scope", application, seat);
        initializeNorth();
        for (var actor : List.of(BACKUP, SECOND_MANAGER)) denied(submit(actor, "/offer/issue", form));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_ISSUE")).sorted().toList();
        long assignment = owner.required("assignmentId").asLong();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), assignment));
        denied(issue(form));
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().sorted().toList()), assignment));
        assertTrue(success(detail(HR, (Long) form.get("offerId"))).required("canIssue").asBoolean());
        success(send(MANAGER, "revoke", revoke(owner, "early-revoke")));
        denied(issue(form));
        facts(0, 1);
    }

    @Test
    void issueRechecksRulesAndTerms() throws Exception {
        var form = command("policy", application, seat);
        var policy = bean(OfferProperties.class);
        rejected(issue(form));
        policy.setRules(List.of(rule(WEST, "v1")));
        rejected(issue(form));
        allowIssue();
        var view = success(detail(HR, (Long) form.get("offerId")));
        assertTrue(view.required("canIssue").asBoolean());
        var changed = rule(WEST, "v2");
        changed.setIssueEnabled(true);
        var original = policy.getRules().get(0);
        policy.setRules(List.of(original, changed));
        rejected(issue(form));
        policy.setRules(List.of(changed));
        rejected(issue(form));
        form.put("ruleVersion", "v2");
        assertEquals(1, db.update("UPDATE t_opening SET location='Moved' WHERE opening_id=?", opening));
        rejected(issue(form));
        facts(0, 1);
        assertEquals(1, db.update("UPDATE t_opening SET location='Initial' WHERE opening_id=?", opening));
        success(issue(form));
        assertEquals("v2", db.queryForObject("SELECT rule_version FROM t_offer_issue", String.class));
        facts(1, 0);
    }

    @Test
    void issueRejectsControlledFields() throws Exception {
        allowIssue();
        var form = command("strict", application, seat);
        for (String field : List.of("ruleMatched", "approvalResult", "issuedBy", "occupationId", "amount")) {
            var controlled = new HashMap<>(form);
            controlled.put(field, field.equals("amount") ? null : true);
            rejected(issue(controlled));
        }
        for (String version : List.of("expectedVersion", "contentVersion")) {
            var stale = new HashMap<>(form);
            stale.put(version, 2);
            rejected(issue(stale));
        }
        facts(0, 1);
        success(issue(form));
        facts(1, 0);
    }

    @Test
    void issueFailureRollsBack() throws Exception {
        allowIssue();
        var form = command("rollback", application, seat);
        db.execute("ALTER TABLE t_offer_issue ADD CONSTRAINT fixture_no_issue CHECK (request_id <> 'issue-rollback')");
        try {
            rejected(issue(form));
            facts(0, 1);
            counts(1);
            assertEquals(0, count("SELECT count(*) FROM t_seat_occupation"));
            assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE stage='INTERVIEW' AND exited_at IS NULL"));
        } finally {
            db.execute("ALTER TABLE t_offer_issue DROP CONSTRAINT fixture_no_issue");
        }
        success(issue(form));
        facts(1, 0);
    }

    @Test
    void baselineFiveSeatGroupsAndMultipleDrafts() throws Exception {
        allowIssue();
        var batch = job("baseline", 5);
        long jobId = batch.required("openingId").asLong();
        long firstApplicant = 0;
        for (int i = 0; i < 4; i++) {
            String key = "baseline-" + i;
            long applicant = register(key, jobId);
            advance(applicant, key);
            long target = batch.required("seatIds").required(i).asLong();
            if (i == 0) {
                firstApplicant = applicant;
                command("additional", applicant, target);
            }
            var request = command(key, applicant, target);
            var issued = success(issue(request));
            assertEquals(issued, success(issue(request)));
            if (i == 0) continue;
            var response = reply(issued, i == 1 ? "REJECT" : "ACCEPT");
            response.put("requestId", "decision-" + i);
            success(respond(response));
            if (i == 3) {
                var view = success(detail(HR, issued.required("offerId").asLong()));
                var confirmation = arrival(issued, view);
                rejected(submit(BACKUP, "/offer/confirmArrival", confirmation));
                success(submit(HR, "/offer/confirmArrival", confirmation));
            }
        }
        var groups = db.queryForList("""
                SELECT CASE
                    WHEN s.status='OPEN' AND o.occupation_id IS NULL THEN 'free'
                    WHEN s.status='FILLED' AND r.decision='ACCEPT' AND b.verified_at IS NOT NULL THEN 'arrived'
                    WHEN s.status='OCCUPIED' AND i.offer_id IS NOT NULL AND r.response_id IS NULL THEN 'waiting'
                    WHEN s.status='OCCUPIED' AND r.decision='REJECT' AND r.released_at IS NULL THEN 'release'
                    WHEN s.status='OCCUPIED' AND r.decision='ACCEPT' AND b.onboarding_id IS NOT NULL
                         AND b.verified_at IS NULL THEN 'pending'
                    ELSE 'inconsistent' END AS kind
                FROM t_opening_seat s
                LEFT JOIN t_seat_occupation o ON s.seat_id=o.seat_id AND o.released_at IS NULL
                LEFT JOIN t_offer_issue i ON o.occupation_id=i.occupation_id
                LEFT JOIN t_offer_response r ON i.offer_id=r.offer_id
                LEFT JOIN t_onboarding b ON b.offer_id=r.offer_id
                WHERE s.company_id=? AND s.opening_id=? ORDER BY s.seat_id
                """, String.class, company, jobId);
        assertEquals(List.of("waiting", "release", "pending", "arrived", "free"), groups);
        var snapshot = baseline(company);
        assertEquals(5L, snapshot.get("offers"));
        assertEquals(1L, snapshot.get("multi_offer_apps"));
        assertEquals(0L, snapshot.get("mapping_errors"));
        long ambiguous = firstApplicant;
        withRolledBackFixture(() -> {
            assertEquals(1, db.update("""
                    INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,exited_at,entered_by)
                    SELECT company_id,application_id,stage,entered_at,exited_at,entered_by
                    FROM t_stage_visit WHERE application_id=? AND stage='INTERVIEW'
                    """, ambiguous));
            assertEquals(2L, baseline(company).get("offer_errors"));
        });
        assertEquals(snapshot, baseline(company));
    }

    private JsonNode issued(String key) throws Exception {
        allowIssue();
        return success(issue(command(key, application, seat)));
    }

    private Map<String, Object> action(JsonNode issue, int version, String key) {
        return new HashMap<>(Map.of("offerId", issue.required("offerId").asLong(),
                "occupationId", issue.required("occupationId").asLong(), "contentVersion", 1,
                "expectedVersion", version, "requestId", key, "evidence", "Fixture verification"));
    }

    private Map<String, Object> reply(JsonNode issued, String decision) {
        var result = action(issued, 2, "reply-" + decision);
        result.put("decision", decision);
        result.put("respondedAt", issued.required("issuedAt").asText());
        return result;
    }

    private JsonNode respond(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/respondOffline", form);
    }

    private Map<String, Object> release(JsonNode issued, JsonNode view) {
        var body = action(issued, view.required("version").asInt(), "release");
        body.put("responseId", view.required("responseId").asLong());
        body.put("revoked", true);
        return body;
    }

    private Map<String, Object> arrival(JsonNode issued, JsonNode view) {
        var body = action(issued, 3, "arrival");
        body.put("onboardingId", view.required("onboardingId").asLong());
        body.put("actualDate", Instant.parse(issued.required("issuedAt").asText())
                .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        return body;
    }

    private JsonNode filtered(long actor, String status) throws Exception {
        return success(submit(actor, "/offer/queryPage", Map.of("companyId", company, "pageNum", 1,
                "pageSize", 10, "workStatus", status)));
    }

    private void responseFacts(boolean accepted) {
        assertEquals(1, count("SELECT count(*) FROM t_offer_response"));
        assertEquals(accepted ? 1 : 0, count("SELECT count(*) FROM t_onboarding"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        assertEquals(1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL"));
        assertEquals(accepted ? "PENDING_ARRIVAL" : "REJECTED",
                db.queryForObject("SELECT stage FROM t_application WHERE application_id=?", String.class, application));
        assertEquals(accepted ? "ACCEPTED" : "REJECTED", db.queryForObject("SELECT status FROM t_offer", String.class));
    }

    @Test
    void onlineResponse() throws Exception {
        verifyOnline("ACCEPT");
    }

    @Test
    void onlineRejection() throws Exception {
        verifyOnline("REJECT");
    }

    @Test
    void competingReplies() throws Exception {
        verifyOnline("RACE");
    }

    @Test
    void portalWithdrawalBlocksAcceptance() throws Exception {
        verifyOnline("WITHDRAW");
    }

    private void verifyOnline(String decision) throws Exception {
        var issued = issued("online");
        long access = db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('a',64)) RETURNING access_id
                """,Long.class,company,application);
        var api = bean(org.openats.modules.application.api.OnlineOffer.class);
        var offer = api.current(application);
        var reply = new org.openats.modules.application.api.OnlineOffer.Reply(offer.offerId(),offer.version(),
                offer.contentVersion(),offer.occupationId(),decision);
        if ("RACE".equals(decision)) {
            var online = new org.openats.modules.application.api.OnlineOffer.Reply(offer.offerId(),offer.version(),
                    offer.contentVersion(),offer.occupationId(),"ACCEPT");
            var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                var results = pool.<Boolean>invokeAll(List.of(
                        () -> api.respond(company,application,access,online),
                        () -> respond(reply(issued,"REJECT")).required("code").asInt()==0));
                boolean accepted = results.get(0).get();
                assertNotEquals(accepted,results.get(1).get());
                responseFacts(accepted);
            } finally {
                pool.shutdownNow();
            }
            return;
        }
        if ("WITHDRAW".equals(decision)) {
            var token = java.util.UUID.randomUUID().toString();
            var digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            db.update("UPDATE t_portal_access SET session_hash=?,session_until=now()+interval '1 minute' WHERE access_id=?",digest,access);
            long version = db.queryForObject("SELECT version FROM t_application WHERE application_id=?",Long.class,application);
            var portal = bean(org.openats.modules.application.service.PortalService.class);
            assertEquals("PENDING",portal.withdraw(token,version).getData().withdrawal());
            rejected(respond(reply(issued,"ACCEPT")));
            assertFalse(api.respond(company,application,access,new org.openats.modules.application.api.OnlineOffer.Reply(
                    offer.offerId(),offer.version(),offer.contentVersion(),offer.occupationId(),"ACCEPT")));
            assertEquals(0,count("SELECT count(*) FROM t_offer_response"));
            return;
        }
        assertFalse(api.respond(company,application+1,access,reply));
        assertFalse(api.respond(company,application,access,new org.openats.modules.application.api.OnlineOffer.Reply(
                offer.offerId(),offer.version(),offer.contentVersion()+1,offer.occupationId(),decision)));
        assertTrue(api.respond(company,application,access,reply));
        assertTrue(api.respond(company,application,access,reply));
        assertNull(api.current(application));
        responseFacts("ACCEPT".equals(decision));
        rejected(respond(reply(issued,"ACCEPT".equals(decision) ? "REJECT" : "ACCEPT")));
        var timeline = bean(org.openats.modules.application.mapper.PortalMapper.class);
        assertTrue(timeline.progress(-1L).isEmpty());
        if ("ACCEPT".equals(decision)) {
            var before = timeline.progress(access);
            assertEquals("待到岗",before.get(before.size()-1).label());
            var form = arrival(issued,success(detail(HR,offer.offerId())));
            success(submit(HR,"/offer/confirmArrival",form));
            var after = timeline.progress(access);
            assertEquals(before.size()+1,after.size());
            assertEquals("已到岗",after.get(before.size()).label());
            assertNotNull(after.get(before.size()).enteredAt());
        }
        if ("REJECT".equals(decision)) {
            var ended = timeline.progress(access);
            assertEquals("应聘已结束",ended.get(ended.size()-1).label());
            var form = release(issued,success(detail(HR,offer.offerId())));
            var receipt = success(submit(HR,"/offer/confirmRelease",form));
            assertEquals(receipt,success(submit(HR,"/offer/confirmRelease",form)));
            assertEquals(1,count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NOT NULL"));
        }
    }

    @Test
    void offlineAuthorityAndVersion() throws Exception {
        var issued = issued("authorize");
        var request = reply(issued, "ACCEPT");
        for (long actor : List.of(BACKUP, SECOND_MANAGER)) rejected(submit(actor, "/offer/respondOffline", request));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_RESPOND")).sorted().toList();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong()));
        denied(respond(request));
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().sorted().toList()), owner.required("assignmentId").asLong()));
        for (var entry : Map.of("expectedVersion", 1, "contentVersion", 2, "occupationId", 999999L,
                "evidence", " ", "respondedAt", "2099-01-01T00:00:00Z", "recordedBy", HR).entrySet()) {
            var invalid = new HashMap<>(request);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(respond(invalid));
        }
        var early = new HashMap<>(request);
        early.put("respondedAt", Instant.parse(issued.required("issuedAt").asText()).minusSeconds(60).toString());
        rejected(respond(early));
        assertEquals(0, count("SELECT count(*) FROM t_offer_response"));
        var receipt = success(respond(request));
        hidden(receipt);
        assertEquals(receipt, success(respond(request)));
        rejected(respond(reply(issued, "REJECT")));
        request.put("decision", "REJECT");
        rejected(respond(request));
        responseFacts(true);
    }

    // Hold the first transaction open until PostgreSQL observes the other connection waiting.
    private JsonNode orderedRace(Callable<JsonNode> first, Callable<JsonNode> second) throws Exception {
        var locked = new CountDownLatch(1);
        var jdbc = new JdbcTemplate(bean(javax.sql.DataSource.class));
        var tx = new TransactionTemplate(bean(PlatformTransactionManager.class));
        var replies = concurrently(() -> tx.execute(status -> {
            try {
                var result = first.call();
                success(result);
                locked.countDown();
                for (int i = 0; i < 250; i++) {
                    if (Boolean.TRUE.equals(jdbc.queryForObject("""
                            SELECT EXISTS(SELECT FROM pg_locks WHERE NOT granted
                              AND pg_backend_pid() = ANY(pg_blocking_pids(pid)))
                            """, Boolean.class))) return result;
                    Thread.sleep(20);
                }
                throw new AssertionError("No competing transaction observed");
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        }), () -> {
            assertTrue(locked.await(10, TimeUnit.SECONDS));
            return second.call();
        });
        return replies.get(1);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void issueAndRevocationCommitOrder(boolean issueFirst) throws Exception {
        allowIssue();
        var form = command("ordered", application, seat);
        assertTrue(success(detail(HR, (Long) form.get("offerId"))).required("canIssue").asBoolean());
        Callable<JsonNode> stop = () -> send(MANAGER, "revoke", revoke(owner, "ordered-stop"));
        if (issueFirst) success(orderedRace(() -> issue(form), stop));
        else denied(orderedRace(stop, () -> issue(form)));
        denied(issue(form));
        facts(issueFirst ? 1 : 0, issueFirst ? 0 : 1);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void oppositeDecisionsCommitOrder(boolean acceptFirst) throws Exception {
        var issued = issued("ordered");
        var first = reply(issued, acceptFirst ? "ACCEPT" : "REJECT");
        var second = reply(issued, acceptFirst ? "REJECT" : "ACCEPT");
        rejected(orderedRace(() -> respond(first), () -> respond(second)));
        success(respond(first));
        responseFacts(acceptFirst);
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void oppositeDecisionsRace() throws Exception {
        var issued = issued("race");
        var replies = concurrently(() -> respond(reply(issued, "REJECT")), () -> respond(reply(issued, "ACCEPT")));
        int winner = replies.get(0).required("code").asInt() == 0 ? 0 : 1;
        var accepted = success(replies.get(winner));
        rejected(replies.get(1 - winner));
        assertEquals(accepted, success(respond(reply(issued, winner == 1 ? "ACCEPT" : "REJECT"))));
        responseFacts(winner == 1);
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void confidentialReleaseScope() throws Exception {
        var grant = grant(company, "grant-supervisor");
        grant.put("employeeId", OTHER);
        grant.put("roleCode", "R03");
        grant.put("actions", List.of("OFFER_REASSIGN"));
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var issued = issued("confidential");
        assertTrue(register("after-last-seat") > 0);
        long id = issued.required("offerId").asLong();
        success(respond(reply(issued, "REJECT")));
        var view = success(detail(OTHER, id));
        var body = action(issued, 3, "move-before-change");
        body.put("responseId", view.required("responseId").asLong());
        body.put("previousAssignmentId", view.required("handlerAssignmentId").asLong());
        body.put("newEmployeeId", BACKUP);
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_RELEASE")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong());
        var preview = Map.of("openingId", opening, "expectedVersion", 1, "confidential", true);
        assertFalse(success(submit(HR, "/opening/changePreview", preview)).required("allowed").asBoolean());
        var restrict = Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true);
        rejected(submit(HR, "/opening/setConfidentiality", restrict));
        success(submit(OTHER, "/offer/reassign", body));
        assertTrue(success(submit(HR, "/opening/changePreview", preview)).required("allowed").asBoolean());
        success(submit(HR, "/opening/setConfidentiality", restrict));
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
        rejected(detail(OTHER, id));
        rejected(submit(OTHER, "/offer/reassign", body));
        var assigned = success(detail(BACKUP, id));
        assertEquals(1, filtered(BACKUP, "PENDING_RELEASE").required("total").asInt());
        rejected(submit(OTHER, "/offer/confirmRelease", release(issued, assigned)));
        success(submit(BACKUP, "/offer/confirmRelease", release(issued, assigned)));
    }

    @Test
    void refusalReassignmentIsScoped() throws Exception {
        var grant = grant(company, "grant-supervisor");
        grant.put("employeeId", OTHER);
        grant.put("roleCode", "R03");
        grant.put("actions", List.of("OFFER_REASSIGN"));
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var issued = issued("reassign");
        long id = issued.required("offerId").asLong();
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
        success(respond(reply(issued, "REJECT")));
        rejected(respond(reply(issued, "ACCEPT")));
        responseFacts(false);
        var pending = filtered(OTHER, "PENDING_RELEASE");
        assertEquals(1, pending.required("total").asInt());
        hidden(pending);
        var view = success(detail(OTHER, id));
        hidden(view);
        assertTrue(view.required("canReassign").asBoolean());
        assertFalse(view.required("canRelease").asBoolean());
        var body = action(issued, 3, "reassign");
        body.put("responseId", view.required("responseId").asLong());
        body.put("previousAssignmentId", view.required("handlerAssignmentId").asLong());
        body.put("newEmployeeId", BACKUP);
        rejected(submit(HR, "/offer/reassign", body));
        rejected(submit(OTHER, "/offer/confirmRelease", release(issued, view)));
        var invalid = new HashMap<>(body);
        invalid.put("newEmployeeId", SECOND_MANAGER);
        rejected(submit(OTHER, "/offer/reassign", invalid));
        invalid = new HashMap<>(body);
        invalid.put("previousAssignmentId", 999999L);
        rejected(submit(OTHER, "/offer/reassign", invalid));
        var receipt = success(submit(OTHER, "/offer/reassign", body));
        assertEquals(4, receipt.required("version").asInt());
        assertEquals(receipt, success(submit(OTHER, "/offer/reassign", body)));
        responseFacts(false);
        var assigned = success(detail(BACKUP, id));
        hidden(assigned);
        assertEquals(BACKUP, assigned.required("handlerEmployeeId").asLong());
        assertEquals(view.required("responseId"), assigned.required("responseId"));
        assertTrue(assigned.required("canRelease").asBoolean());
        assertEquals(1, filtered(BACKUP, "PENDING_RELEASE").required("total").asInt());
        var command = release(issued, assigned);
        rejected(submit(HR, "/offer/confirmRelease", command));
        responseFacts(false);
        success(submit(BACKUP, "/offer/confirmRelease", command));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OPEN'"));
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
    }

    @Test
    void oldReleaseProtectsLaterOccupation() throws Exception {
        long other = register("replacement");
        advance(other, "advance-replacement");
        var opened = db.queryForObject("SELECT opened_at FROM t_opening_seat", java.sql.Timestamp.class);
        var issued = issued("first");
        long id = issued.required("offerId").asLong();
        success(respond(reply(issued, "REJECT")));
        var view = success(detail(HR, id));
        var form = release(issued, view);
        for (var entry : Map.of("revoked", false, "responseId", 999999L, "occupationId", 999999L,
                "contentVersion", 2, "expectedVersion", 2, "evidence", " ").entrySet()) {
            var invalid = new HashMap<>(form);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(submit(HR, "/offer/confirmRelease", invalid));
        }
        rejected(submit(BACKUP, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        var receipt = success(submit(HR, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_offer_response WHERE released_at IS NOT NULL"));
        assertEquals(1, filtered(HR, "RELEASED").required("total").asInt());
        var next = success(issue(command("replacement", other, seat)));
        assertNotEquals(issued.required("occupationId"), next.required("occupationId"));
        assertEquals(receipt, success(submit(HR, "/offer/confirmRelease", form)));
        form.put("requestId", "late-release");
        rejected(submit(HR, "/offer/confirmRelease", form));
        form.put("occupationId", next.required("occupationId").asLong());
        rejected(submit(HR, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NOT NULL"));
        assertEquals(next.required("occupationId").asLong(), db.queryForObject(
                "SELECT occupation_id FROM t_seat_occupation WHERE released_at IS NULL", Long.class).longValue());
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        assertEquals(opened, db.queryForObject("SELECT opened_at FROM t_opening_seat", java.sql.Timestamp.class));
    }

    @Test
    void reportRepeatedFill() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,315),(43007,316)");
        long replacement=register("second-fill");
        advance(replacement,"next-visit");
        var first=issued("original-fill");
        success(respond(reply(first,"REJECT")));
        success(submit(HR,"/offer/confirmRelease",release(first,success(detail(HR,first.get("offerId").asLong())))));
        var next=success(issue(command("next-fill",replacement,seat)));
        success(respond(reply(next,"ACCEPT")));
        // Reproduce historical acceptance followed by release in a disposable reporting fixture.
        db.update("UPDATE t_opening_seat SET opened_at='2025-01-01 00:00+08'");
        db.update("UPDATE t_seat_occupation SET occupied_at='2025-01-05 00:00+08',released_at='2025-01-10 00:00+08' WHERE released_at IS NOT NULL");
        db.update("UPDATE t_offer_response SET decision='ACCEPT',released_at=NULL,responded_at='2025-01-08 00:00+08' WHERE decision='REJECT'");
        db.update("UPDATE t_offer_response SET responded_at='2025-01-12 00:00+08' WHERE offer_id=?",next.get("offerId").asLong());
        db.update("UPDATE t_onboarding SET actual_date='2025-01-15',verified_at='2025-01-16 00:00+08',verified_by=?",HR);
        var q=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        var fills=success(submit(HR,"/application/report/detail",q)).required("fills");
        assertEquals(2,fills.size());
        assertEquals(7,fills.get(0).get("days").asInt());
        assertEquals(11,fills.get(1).get("days").asInt());
        assertEquals(fills.get(0).get("seat"),fills.get(1).get("seat"));
        for(int day:List.of(15,16)) {
            var date="2025-01-"+day;
            var filter=Map.of("company",company,"openings",List.of(opening),"start",date,"end",date);
            assertEquals(day==15?1:0,success(submit(HR,"/application/report/query",filter)).get("result").get("arrivals").asInt());
        }
    }

    @Test
    void versionChangeInvalidatesDraftWithoutChangingVisit() throws Exception {
        allowIssue();
        var request = command("stale-version", application, seat);
        long id = (long) request.get("offerId");
        var before = success(detail(HR, id));
        assertTrue(before.required("canIssue").asBoolean());
        assertTrue(before.required("currentVisit").asBoolean());
        assertEquals(1, db.update("UPDATE t_application SET version=version+1 WHERE application_id=?", application));
        var after = success(detail(HR, id));
        assertEquals(before.required("visitId"), after.required("visitId"));
        assertFalse(after.required("currentVisit").asBoolean());
        assertFalse(after.required("canIssue").asBoolean());
        assertFalse(success(page(HR, company)).required("list").required(0).required("canIssue").asBoolean());
        rejected(issue(request));
        assertEquals(0, count("SELECT count(*) FROM t_offer_issue"));
    }

    @Test
    void referralReward() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,308)");
        var approval=bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        approval.setFields(List.of("SALARY","CONTACT"));
        db.update("UPDATE t_recruiting_assignment SET fields='CONTACT,SALARY' WHERE assignment_id=?",backupAssignment);

        db.update("""
                INSERT INTO t_opening_jd_revision(company_id,opening_id,revision_no,body_format,responsibilities,requirements,created_by,created_assignment_id)
                SELECT company_id,opening_id,1,'MARKDOWN','Job','SQL',owner_employee_id,owner_assignment_id FROM t_opening WHERE opening_id=?
                """, opening);
        db.update("UPDATE t_opening SET jd_revision_no=1 WHERE opening_id=?", opening);
        long pub = db.queryForObject("""
                INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content)
                SELECT company_id,opening_id,period_id,1,?,now()-interval '1 hour',now()+interval '10 days',
                '{"title":"分析师","englishTitle":"Analyst","description":"工作","englishDescription":"Work","location":"上海","category":"SOCIAL","requiredFields":["EDUCATION"],"resumeOptional":true,"currency":"CNY","payPeriod":"MONTH"}'::jsonb
                FROM t_opening_period WHERE opening_id=? RETURNING publication_id
                """, Long.class, HR, opening);
        long id=db.queryForObject("""
            INSERT INTO t_referral(company_id,opening_id,publication_id,employee_id,request_id,name,email,
                application_id,status,verified_at,verified_by,protected_until,evidence)
            VALUES(?,?,?,41004,gen_random_uuid(),'Example','test@example.invalid',?,'CONFIRMED',now(),?,now()+interval '90 days','confirmed')
            RETURNING referral_id""",Long.class,company,opening,pub,application,HR);
        db.update("INSERT INTO t_referral_decision VALUES(?,1,?,false,'first',?,now())",application,id,HR);
        var form=new HashMap<String,Object>(Map.of("id",id,"version",1,"action","ELIGIBLE","amount",100,"currency","CNY","receipt","eligible"));
        String path="/application/referral/reward";
        rejected(submit(BACKUP,path,form));
        var issue=issued("reward");
        success(respond(reply(issue,"ACCEPT")));
        success(submit(HR,"/offer/confirmArrival",arrival(issue,success(detail(HR,issue.required("offerId").asLong())))));
        denied(submit(HR,path,form));
        for(String action:List.of("ELIGIBLE","PAID","REVERSED")) {
            form.put("action",action);
            form.put("receipt","receipt-"+action);
            var replies = concurrently(() -> submit(BACKUP,path,form), () -> submit(BACKUP,path,form));
            success(replies.get(0));
            success(replies.get(1));
        }
        assertEquals(3,count("SELECT count(*) FROM t_referral_reward"));
    }

    @Test
    void arrivalRequiresAcceptedVersionAndAuthority() throws Exception {
        var issued = issued("arrival");
        var early = action(issued, 2, "early-arrival");
        early.put("onboardingId", 1);
        early.put("actualDate", "2025-03-15");
        rejected(submit(HR, "/offer/confirmArrival", early));
        success(respond(reply(issued, "ACCEPT")));
        var view = success(detail(HR, issued.required("offerId").asLong()));
        assertTrue(view.required("canConfirmArrival").asBoolean());
        var command = arrival(issued, view);
        for (var entry : Map.of("actualDate", "2099-01-01", "onboardingId", 999999L,
                "occupationId", 999999L, "verifiedAt", "2025-01-02T00:00:00Z", "evidence", " ").entrySet()) {
            var invalid = new HashMap<>(command);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(submit(HR, "/offer/confirmArrival", invalid));
        }
        rejected(submit(BACKUP, "/offer/confirmArrival", command));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_ARRIVAL")).sorted().toList();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong()));
        denied(submit(HR, "/offer/confirmArrival", command));
        responseFacts(true);
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().sorted().toList()), owner.required("assignmentId").asLong()));
        var receipt = success(submit(HR, "/offer/confirmArrival", command));
        assertEquals(receipt, success(submit(HR, "/offer/confirmArrival", command)));
        command.put("requestId", "other-arrival");
        rejected(submit(HR, "/offer/confirmArrival", command));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'"));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE stage='ARRIVED'"));
        assertEquals(1, filtered(HR, "ARRIVED").required("total").asInt());
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,315),(43007,316)");
        db.update("UPDATE t_opening_seat SET opened_at='2025-01-01 00:00+08'");
        db.update("UPDATE t_offer_response SET responded_at='2025-01-08 00:00+08'");
        db.update("UPDATE t_onboarding SET actual_date='2025-01-15',verified_at='2025-01-16 00:00+08'");
        var q=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        var stats=success(submit(HR,"/application/report/query",q)).required("result");
        assertEquals(1,stats.required("arrivals").asInt());
        assertEquals(1,stats.required("fills").asInt());
        assertEquals(6,stats.required("averageAcceptDays").asInt());
        var cycle=success(submit(HR,"/application/report/detail",q)).required("fills").get(0);
        assertEquals("2025-01-15",cycle.required("arrived").asText());
        assertTrue(cycle.hasNonNull("verified"));
        assertEquals(1, count("SELECT count(*) FROM t_offer WHERE status='ACCEPTED'"));
    }

    private JsonNode issueWithPlan(String date) throws Exception {
        allowIssue();
        var body = draft("dated");
        if (date == null) body.remove("agreedDate");
        else body.put("agreedDate", date);
        long id = success(save(body)).required("offerId").asLong();
        return success(issue(Map.of("offerId", id, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "dated-issue")));
    }

    @Test
    void plannedAndActualDatesRemainIndependent() throws Exception {
        assertEquals(1, db.update("UPDATE t_opening_seat SET target_date=DATE '2025-03-10' WHERE seat_id=?", seat));
        var issued = issueWithPlan("2025-03-12");
        long id = issued.required("offerId").asLong();
        assertEquals(1, db.update("UPDATE t_offer_issue SET issued_at=TIMESTAMPTZ '2025-03-10 00:00:00+00'"));
        assertEquals(1, db.update("UPDATE t_seat_occupation SET occupied_at=TIMESTAMPTZ '2025-03-10 00:00:00+00'"));
        var request = reply(issued, "ACCEPT");
        request.put("respondedAt", "2025-03-10T16:30:00Z");
        success(respond(request));
        var view = success(detail(HR, id));
        assertEquals("2025-03-12", view.required("plannedDate").asText());
        assertFalse(view.hasNonNull("actualDate"));
        assertEquals(1, filtered(HR, "PENDING_ARRIVAL").required("total").asInt());
        responseFacts(true);
        var arrival = arrival(issued, view);
        arrival.put("actualDate", "2025-03-10");
        rejected(submit(HR, "/offer/confirmArrival", arrival));
        arrival.put("actualDate", "2025-03-15");
        success(submit(HR, "/offer/confirmArrival", arrival));
        assertEquals(1, count("""
                SELECT count(*) FROM t_opening_period p JOIN t_onboarding n ON p.full_fact_id=n.onboarding_id
                WHERE n.actual_date=DATE '2025-03-15' AND n.verified_at=p.full_notified_at
                  AND p.full_notice_status='PENDING'
                """));
        var verified = success(detail(HR, id));
        assertEquals("2025-03-15", verified.required("actualDate").asText());
        assertEquals("2025-03-12", verified.required("plannedDate").asText());
        assertTrue(verified.hasNonNull("verifiedAt"));
        // Replay a fixed historical verification near midnight in two display zones.
        assertEquals(1, db.update("UPDATE t_onboarding SET verified_at=TIMESTAMPTZ '2025-03-16 00:30:00+08'"));
        var history = success(detail(HR, id));
        var time = Instant.parse(history.required("verifiedAt").asText());
        assertEquals("2025-03-16", time.atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        assertEquals("2025-03-15", time.atZone(java.time.ZoneOffset.UTC).toLocalDate().toString());
        assertEquals("2025-03-15", history.required("actualDate").asText());
        assertEquals("2025-03-12", history.required("plannedDate").asText());
        assertTrue(verified.hasNonNull("verifiedAt"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE target_date=DATE '2025-03-10'"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_onboarding WHERE planned_date=DATE '2025-03-12'
                  AND actual_date=DATE '2025-03-15' AND (verified_at AT TIME ZONE 'Asia/Shanghai')::date > actual_date
                """));
    }

    @Test
    void arrivalRollbackAndMissingPlan() throws Exception {
        var issued = issueWithPlan(null);
        success(respond(reply(issued, "ACCEPT")));
        var view = success(detail(HR, issued.required("offerId").asLong()));
        assertFalse(view.hasNonNull("plannedDate"));
        var form = arrival(issued, view);
        db.execute("ALTER TABLE t_offer_action ADD CONSTRAINT fixture_no_arrival CHECK (request_id <> 'arrival')");
        try {
            var error = audited(HR, post("/offer/confirmArrival").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(form)), "DataIntegrityViolationException",
                    AMOUNT, "Fixture verification", "fixture_no_arrival");
            rejected(error);
            assertFalse(error.toString().contains("Fixture verification"));
            assertFalse(error.toString().contains("fixture_no_arrival"));
            responseFacts(true);
            assertEquals(1, count("SELECT count(*) FROM t_onboarding WHERE planned_date IS NULL"
                    + " AND actual_date IS NULL AND verified_at IS NULL"));
            assertEquals(0, count("SELECT count(*) FROM t_offer_action WHERE request_id='arrival'"));
            assertEquals(1, count("SELECT count(*) FROM t_offer WHERE status='ACCEPTED' AND version=3"));
        } finally {
            db.execute("ALTER TABLE t_offer_action DROP CONSTRAINT fixture_no_arrival");
        }
        success(submit(HR, "/offer/confirmArrival", form));
        assertEquals(1, count("SELECT count(*) FROM t_onboarding WHERE planned_date IS NULL"
                + " AND actual_date IS NOT NULL AND verified_at IS NOT NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'"));
    }

    @Test
    void auditSeparatesMenuDenialFromBusinessDenialWithoutRevealingExistence() throws Exception {
        initializeNorth();
        var issued = issued("audit");
        long id = issued.required("offerId").asLong();
        var path = "/offer/detail/{id}";
        var ownerView = success(audited(HR, get(path, id), null, AMOUNT));
        assertEquals(AMOUNT, ownerView.required("amount").asText());
        var menuDenied = audited(MANAGER, get(path, id), "AuthorizationDeniedException|AccessDeniedException", AMOUNT);
        denied(menuDenied);
        assertEquals(menuDenied, detail(MANAGER, Long.MAX_VALUE));
        var scopedDenied = audited(SECOND_MANAGER, get(path, id), null, AMOUNT);
        denied(scopedDenied);
        assertEquals(scopedDenied, detail(SECOND_MANAGER, Long.MAX_VALUE));
        assertEquals(scopedDenied, detail(BACKUP, id));
    }

    @Test
    void auditExcludesEvidenceAcrossDecisionReplayAndRevocation() throws Exception {
        var issued = issued("audit-proof");
        var command = reply(issued, "ACCEPT");
        var proof = "private-offline-proof-9105";
        command.put("evidence", proof);
        var payload = json.writeValueAsBytes(command);
        for (int attempt = 0; attempt < 2; attempt++) {
            var receipt = success(audited(HR, post("/offer/respondOffline").contentType(MediaType.APPLICATION_JSON)
                    .content(payload), null, proof, AMOUNT));
            hidden(receipt);
            assertFalse(receipt.toString().contains(proof));
        }
        long id = issued.required("offerId").asLong();
        assertFalse(success(detail(HR, id)).toString().contains(proof));
        success(send(MANAGER, "revoke", revoke(owner, "end-access")));
        denied(audited(HR, post("/offer/respondOffline").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, proof, AMOUNT));
        assertEquals(1, count("SELECT count(*) FROM t_offer_response"));
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void rejectedBindingHasOnlySafeMetadata() throws Exception {
        String marker = "invalid-quote-51003";
        var form = draft("invalid-input");
        form.put("amount", marker);
        var invalid = audited(HR, post("/offer/create").contentType(MediaType.APPLICATION_JSON)
                .header("User-Agent", marker).content(json.writeValueAsBytes(form)),
                "MethodArgumentNotValidException", marker);
        rejected(invalid);
        assertFalse(invalid.toString().contains(marker));
        form.put("unexpected", marker);
        rejected(audited(HR, post("/offer/create").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(form)), "HttpMessageNotReadableException", marker));
        counts(0);
    }
}
