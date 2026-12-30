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
            "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "ONBOARD_EXPORT", "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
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
        db.batchUpdate("DELETE FROM t_offer_config_revision","DELETE FROM t_referral_reward","DELETE FROM t_referral_decision","DELETE FROM t_referral",
                "DELETE FROM t_opening_publication","UPDATE t_opening SET jd_revision_no=NULL","DELETE FROM t_opening_jd_revision",
                "DELETE FROM t_offer_action", "DELETE FROM t_onboarding", "DELETE FROM t_offer_response", "DELETE FROM t_portal_access",
                "DELETE FROM t_offer_issue", "DELETE FROM t_offer_review_event", "DELETE FROM t_offer_review", "DELETE FROM t_seat_occupation",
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
        hidden(success(perform(HR,get("/offer/catalog/{company}",company))));
        hidden(success(save(draft("write-only"))));
        var rewrite = draft("hidden-revision");
        rewrite.putAll(Map.of("reviseOfferId",id,"draftVersion",1,"contentVersion",1));
        rejected(save(rewrite));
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
        active.setApprovalMode("EXEMPT");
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
        changed.setApprovalMode("EXEMPT");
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

    @Test
    void deadlineWhileBlocked() throws Exception {
        var issue=issued("date-lock");
        assertEquals(1,count("""
            SELECT count(*) FROM t_offer_dispatch WHERE deadline =
            timezone('Asia/Shanghai',(timezone('Asia/Shanghai',issued_at)::date+7)::timestamp)
            """));
        var source=java.util.Objects.requireNonNull(db.getDataSource());
        var pool=java.util.concurrent.Executors.newSingleThreadExecutor();
        try (var blocker=source.getConnection();var sql=blocker.createStatement()) {
            blocker.setAutoCommit(false);
            sql.execute("select offer_id from t_offer for update");
            var waiting=pool.submit(() -> respond(reply(issue,"ACCEPT")));
            boolean locked=false;
            for (int i=0;i<250 && !locked;i++) {
                try(var result=sql.executeQuery("select exists(select from pg_locks where not granted and pg_backend_pid()=any(pg_blocking_pids(pid)))")) {
                    result.next();
                    locked=result.getBoolean(1);
                }
                if (!locked) Thread.sleep(20);
            }
            assertTrue(locked);
            sql.executeUpdate("update t_offer_dispatch set issued_at=now()-interval '7 days',deadline=clock_timestamp()");
            blocker.commit();
            rejected(waiting.get(10,TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
        assertEquals(0,count("select count(*) from t_offer_response"));
        assertEquals(1,count("select count(*) from t_seat_occupation where released_at is null"));
        var dispute=action(issue,2,"dispute");
        dispute.put("operation","DISPUTE");
        dispute.put("issueSeq",1);
        success(submit(HR,"/offer/followup",dispute));
        assertEquals(1,count("select count(*) from t_offer_followup where operation='DISPUTE'"));
        bean(org.openats.modules.offer.service.OfferLifecycleService.class).expire();
        assertEquals(1,count("select count(*) from t_offer_dispatch where state='EXPIRED'"));
    }

    @Test
    void expiryBeforeScanner() throws Exception {
        var issue=issued("expired");
        var api=bean(org.openats.modules.application.api.OnlineOffer.class);
        assertNotNull(api.current(application).deadline());
        db.update("update t_offer_dispatch set issued_at=now()-interval '8 days', deadline=now()");
        assertNull(api.current(application));
        rejected(respond(reply(issue,"ACCEPT")));
        var scanner=bean(org.openats.modules.offer.service.OfferLifecycleService.class);
        scanner.expire();
        scanner.expire();
        assertEquals(1,count("select count(*) from t_offer_dispatch where state='EXPIRED'"));
        var form=action(issue,3,"expiry-release");
        form.put("operation","RELEASE");
        form.put("issueSeq",1);
        success(submit(HR,"/offer/settle",form));
    }

    @Test
    void dispatchLifecycle() throws Exception {
        var issue=issued("lifecycle");
        var withdraw=action(issue,2,"withdraw");
        withdraw.put("operation","WITHDRAW");
        withdraw.put("issueSeq",1);
        rejected(submit(BACKUP,"/offer/followup",withdraw));
        success(submit(HR,"/offer/followup",withdraw));
        rejected(respond(reply(issue,"ACCEPT")));
        var release=action(issue,3,"settle");
        release.put("operation","RELEASE");
        release.put("issueSeq",1);
        rejected(submit(BACKUP,"/offer/settle",release));
        db.execute("alter table t_application add constraint fixture_stop check(stage!='OFFER_CLOSED')");
        try {
            rejected(submit(HR,"/offer/settle",release));
            assertEquals(1,count("select count(*) from t_seat_occupation where released_at is null"));
            assertEquals(0,count("select count(*) from t_offer_followup where operation='RELEASE'"));
        } finally { db.execute("alter table t_application drop constraint fixture_stop"); }
        success(submit(HR,"/offer/settle",release));
        success(submit(HR,"/offer/settle",release));
        assertEquals("OFFER_CLOSED",db.queryForObject("select stage from t_application where application_id=?",String.class,application));
    }

    private JsonNode portalAction(String action,String session,Map<String,?> body) throws Exception {
        var request=post("/portal/"+action).contentType(MediaType.APPLICATION_JSON)
                .header("X-Portal-Session",session).content(json.writeValueAsBytes(body));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void joiningJourney(boolean single) throws Exception {
        var draft=command("journey",application,seat);
        if (single) {
            var decision=requestReview(draft,enableReview());
            success(submit(BACKUP,"/offer/decide",decision));
        } else allowIssue();
        var issued=success(issue(draft));
        long id=issued.required("offerId").asLong();
        String token=java.util.UUID.randomUUID().toString();
        String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        db.update("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,session_hash,session_until)
                VALUES (?,?,'fixture@example.invalid',repeat('b',64),?,now()+interval '10 minutes')
                """,company,application,hash);
        var profile=success(portalAction("profile",token,Map.of()));
        var offer=profile.required("offer");
        assertEquals("2035-03-12",offer.required("agreedDate").asText());
        var answer=new HashMap<String,Object>(Map.of("offerId",id,"contentVersion",1,
                "occupationId",offer.required("occupationId").asLong(),"decision","ACCEPT","version",2));
        rejected(portalAction("respond",token,answer));
        answer.put("issueSeq",offer.required("issueSeq").asInt());
        var accepted=success(portalAction("respond",token,answer));
        assertTrue(accepted.hasNonNull("joining"));
        var confirm=Map.of("offerId",id,"version",3,"operation","CONFIRM","reason","confirmed date");
        rejected(portalAction("joining","invalid",confirm));
        assertTrue(success(portalAction("joining",token,confirm)).required("joining").required("planConfirmed").asBoolean());
        var delay=Map.of("offerId",id,"version",4,"operation","DELAY","reason","relocation","date","2035-06-30");
        success(portalAction("joining",token,delay));
        assertEquals("relocation",success(detail(HR,id)).required("delayReason").asText());
        assertFalse(detail(BACKUP,id).toString().contains("relocation"));
        db.update("DELETE FROM t_role_menu WHERE role_id=43007 AND menu_id=368");
        assertFalse(success(detail(HR,id)).hasNonNull("delayReason"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,368)");
        var decline=Map.of("offerId",id,"version",5,"operation","DECLINE","reason","internal reason");
        rejected(portalAction("joining",token,decline));
        success(submit(HR,"/offer/joining",decline));
        assertFalse(success(detail(HR,id)).hasNonNull("delayReason"));
        var candidate=success(portalAction("profile",token,Map.of()));
        assertFalse(candidate.toString().contains("internal reason"));
        assertEquals("2035-03-12",candidate.required("joining").required("plannedDate").asText());
        for (String operation:List.of("MANUAL","RECEIVED"))
            success(submit(HR,"/offer/handoff",Map.of("companyId",company,"offerId",id,"version",6,
                    "operation",operation,"evidence","verified")));
        var arrive=arrival(issued,success(detail(HR,id)));
        arrive.put("expectedVersion",6);
        rejected(submit(BACKUP,"/offer/confirmArrival",arrive));
        success(submit(HR,"/offer/confirmArrival",arrive));
        success(submit(HR,"/offer/confirmArrival",arrive));
        rejected(portalAction("joining",token,Map.of("offerId",id,"version",7,"operation","ABANDON","reason","late")));
        assertEquals(1,count("select count(*) from t_application where stage='ARRIVED'"));
        assertEquals(1,count("select count(*) from t_opening_seat where status='FILLED'"));
    }

    @Test
    void handoff() throws Exception {
        var issue=issued("file");
        success(respond(reply(issue,"ACCEPT")));
        var cmd=new HashMap<String,Object>(Map.of("companyId",company,"offerId",issue.required("offerId").asLong(),
                "version",3,"operation","MANUAL","evidence","verified"));
        String route="/offer/handoff";
        rejected(submit(BACKUP,route,cmd));
        success(submit(HR,route,cmd));
        cmd.put("operation","RECEIVED");
        success(submit(HR,route,cmd));
        cmd.put("operation","EXPORT");
        var csv=success(submit(HR,route,cmd)).asText().strip()+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        csv+="\n"+csv.lines().toList().get(1)+"\nunknown";
        cmd.put("csv",csv);
        cmd.put("operation","PREVIEW");
        var preview=success(submit(HR,route,cmd));
        assertEquals(1,preview.required("accepted").size());
        assertEquals(2,preview.required("rejected").size());
        assertEquals(0,count("select count(*) from t_onboarding where verified_at is not null"));
        cmd.put("operation","IMPORT");
        cmd.put("token",preview.required("token").asText());
        cmd.put("line",2);
        rejected(submit(BACKUP,route,cmd));
        cmd.put("csv",csv+"x");
        rejected(submit(HR,route,cmd));
        cmd.put("csv",csv);
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",",ACTIONS.stream().filter(a -> !a.equals("OFFER_ARRIVAL")).sorted().toList()),owner.required("assignmentId").asLong());
        rejected(submit(HR,route,cmd));
        assertEquals(0,count("select count(*) from t_onboarding where verified_at is not null"));
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",",ACTIONS.stream().sorted().toList()),owner.required("assignmentId").asLong());
        success(submit(HR,route,cmd));
        success(submit(HR,route,cmd));
        assertEquals(1,count("select count(*) from t_onboarding_handoff where channel='IMPORT'"));
        checkRestore();
    }

    private void checkRestore() throws Exception {
        var copy=restoreSnapshot();
        for (String table:List.of("t_offer","t_offer_review","t_offer_review_event","t_offer_content",
                "t_offer_issue","t_offer_response","t_offer_dispatch","t_offer_followup","t_onboarding",
                "t_onboarding_event","t_onboarding_handoff","t_seat_occupation","t_recruiting_assignment","t_role_menu")) {
            String sql="SELECT md5(coalesce(string_agg(v,',' ORDER BY v),'')) FROM (SELECT to_jsonb(t)::text v FROM "+table+" t) s";
            assertEquals(db.queryForObject(sql,String.class),copy.queryForObject(sql,String.class),table);
        }
    }

    @Test
    void joiningPlan() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43007,334)");
        var issue=issued("joining");
        success(respond(reply(issue,"ACCEPT")));
        long id=issue.required("offerId").asLong();
        var date=java.time.LocalDate.now().plusDays(60);
        long portal=db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('b',64)) RETURNING access_id
                """,Long.class,company,application);
        var service=bean(org.openats.modules.application.api.Joining.class);
        var plan=service.plan(application);
        var cmd=new HashMap<String,Object>(Map.of("offerId",id,"version",plan.version(),"operation","PLAN","reason","verified","date",date.toString()));
        if (plan.plannedDate()==null) success(submit(HR,"/offer/joining",cmd));
        plan=service.plan(application);
        var day=plan.plannedDate().plusDays(200);
        var delay=new org.openats.modules.application.api.Joining.Command(id,plan.version(),"DELAY","travel",day,null,null);
        assertFalse(service.apply(company,application+1,portal,delay));
        assertTrue(service.apply(company,application,portal,delay));
        assertEquals(plan.plannedDate(),service.plan(application).plannedDate());
        cmd.put("operation","APPROVE");
        cmd.put("version",plan.version()+1);
        rejected(submit(BACKUP,"/offer/joining",cmd));
        success(submit(HR,"/offer/joining",cmd));
        assertEquals(day,service.plan(application).plannedDate());
        var bytes=new java.io.ByteArrayOutputStream();
        try (var pdf=new org.apache.pdfbox.pdmodel.PDDocument()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(bytes);
        }
        String content=java.util.Base64.getEncoder().encodeToString(bytes.toByteArray());
        for (int v=0;v<2;v++) {
            var upload=new org.openats.modules.application.api.Joining.Command(id,plan.version()+2+v,"UPLOAD","doc",null,null,content);
            assertTrue(service.apply(company,application,portal,upload));
        }
        cmd.put("version",plan.version()+4);
        cmd.put("operation","DOWNLOAD");
        cmd.put("revision",1);
        rejected(submit(BACKUP,"/offer/joining",cmd));
        assertEquals(content,success(submit(HR,"/offer/joining",cmd)).asText());
        cmd.put("operation","VERIFY");
        rejected(submit(HR,"/offer/joining",cmd));
        cmd.put("revision",2);
        success(submit(HR,"/offer/joining",cmd));
        checkRestore();
        var abandon=new org.openats.modules.application.api.Joining.Command(id,plan.version()+5,"ABANDON","travel",null,null,null);
        assertTrue(service.apply(company,application,portal,abandon));
        assertNull(service.plan(application));
        var release=action(issue,plan.version().intValue()+6,"abandon");
        release.put("operation","RELEASE");
        release.put("issueSeq",1);
        success(submit(HR,"/offer/settle",release));
    }

    @Test
    void withdrawalRace() throws Exception {
        var issue=issued("withdraw-race");
        var form=action(issue,2,"withdraw");
        form.put("operation","WITHDRAW");
        form.put("issueSeq",1);
        rejected(orderedRace(() -> respond(reply(issue,"ACCEPT")), () -> submit(HR,"/offer/followup",form)));
        assertEquals(1,count("SELECT count(*) FROM t_offer_response WHERE decision='ACCEPT'"));
    }

    @Test
    void correctedDispatch() throws Exception { correctAndReply(false); }

    @Test
    void correctedApproval() throws Exception { correctAndReply(true); }

    private void correctAndReply(boolean approval) throws Exception {
        var issue=issued("correction");
        var form=action(issue,2,"correct");
        form.put("operation","CORRECT");
        form.put("issueSeq",1);
        form.put("replacement",Map.of("amount","12000","currency","CNY","period","MONTH"));
        rejected(submit(HR,"/offer/followup",form));
        form.put("unsignedVerified",true);
        success(submit(HR,"/offer/followup",form));
        var api=bean(org.openats.modules.application.api.OnlineOffer.class);
        assertNull(api.current(application));
        form.remove("replacement");
        form.put("contentVersion",2);
        form.put("expectedVersion",3);
        form.put("requestId","resend");
        form.put("operation","RESEND");
        form.put("ruleVersion","v1");
        rejected(submit(HR,"/offer/followup",form));
        form.put("operation","NOTIFY");
        form.put("requestId","verified");
        success(submit(HR,"/offer/followup",form));
        form.put("expectedVersion",4);
        form.put("operation","RESEND");
        form.put("requestId","resend");
        if (!approval) {
            success(submit(HR,"/opening/freezeSeat",freeze(inventory(opening),0,"before-reissue")));
            rejected(submit(HR,"/offer/followup",form));
            success(submit(HR,"/opening/unfreezeSeat",freeze(inventory(opening),0,"resume-reissue")));
        }
        if (approval) {
            long reviewer=enableReview();
            rejected(submit(HR,"/offer/followup",form));
            var cmd=new HashMap<String,Object>(Map.of("offerId",issue.required("offerId").asLong(),
                    "expectedVersion",4,"contentVersion",2,"ruleVersion","v1","requestId","approve-correction"));
            var decision=requestReview(cmd,reviewer);
            checkRestore();
            decision.put("contentVersion",2);
            success(submit(BACKUP,"/offer/decide",decision));
        }
        success(submit(HR,"/offer/followup",form));
        assertEquals(2,api.current(application).issueSeq());
        if (approval) checkRestore();
        var answer=reply(issue,"ACCEPT");
        answer.put("expectedVersion",5);
        answer.put("contentVersion",2);
        answer.put("respondedAt",java.time.Instant.now().toString());
        rejected(respond(answer));
        answer.remove("issueSeq");
        rejected(respond(answer));
        answer.put("issueSeq",2);
        success(respond(answer));
        if (!approval) verifyReissueMetrics(issue);
    }

    private void verifyReissueMetrics(JsonNode issue) throws Exception {
        long id=issue.required("offerId").asLong();
        var report=bean(org.openats.modules.application.mapper.ReportMapper.class);
        var period=new org.openats.modules.application.dto.ReportDTO(company,null,List.of(opening),
                java.time.LocalDate.of(2025,1,1),java.time.LocalDate.now().plusDays(1));
        var facts=report.fills(period,report.cutoff(),false);
        assertEquals(1,facts.size());
        assertNotNull(facts.get(0).accepted());
        assertNull(facts.get(0).arrived());
        assertEquals(1,count("select count(*) from t_offer_issue"));
        assertEquals(2,count("select count(*) from t_offer_dispatch"));
        assertEquals(1,filtered(HR,"PENDING_ARRIVAL").required("total").asInt());
        long access=db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('c',64)) RETURNING access_id
                """,Long.class,company,application);
        var joining=bean(org.openats.modules.application.api.Joining.class);
        assertTrue(joining.apply(company,application,access,
                new org.openats.modules.application.api.Joining.Command(id,6L,"ABANDON","travel",null,null,null)));
        assertEquals(0,filtered(HR,"PENDING_ARRIVAL").required("total").asInt());
        assertEquals(1,filtered(HR,"PENDING_RELEASE").required("total").asInt());
        var release=action(issue,7,"after-reissue");
        release.put("issueSeq",2);
        release.put("contentVersion",2);
        release.put("operation","RELEASE");
        success(submit(HR,"/offer/settle",release));
        var after=report.fills(period,report.cutoff(),false);
        assertEquals(1,after.size());
        assertNotNull(after.get(0).released());
        assertNull(after.get(0).arrived());
        assertEquals(0L,report.work(period,report.cutoff()).stream().mapToLong(r -> r.pending()).sum());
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
        result.put("issueSeq",1);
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
                offer.contentVersion(),offer.occupationId(),decision,offer.issueSeq());
        if ("RACE".equals(decision)) {
            var online = new org.openats.modules.application.api.OnlineOffer.Reply(offer.offerId(),offer.version(),
                    offer.contentVersion(),offer.occupationId(),"ACCEPT",offer.issueSeq());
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
                    offer.offerId(),offer.version(),offer.contentVersion(),offer.occupationId(),"ACCEPT",offer.issueSeq())));
            assertEquals(0,count("SELECT count(*) FROM t_offer_response"));
            return;
        }
        assertFalse(api.respond(company,application+1,access,reply));
        assertFalse(api.respond(company,application,access,new org.openats.modules.application.api.OnlineOffer.Reply(
                offer.offerId(),offer.version(),offer.contentVersion()+1,offer.occupationId(),decision,offer.issueSeq())));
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
        // Rebuild the historical issue projection. Pre-v0.5 issues have no implicit deadline.
        db.update("DELETE FROM t_offer_dispatch");
        var migration=java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/046_offer_dispatch.sql"));
        db.execute(migration);
        db.execute(migration);
        assertEquals(1,count("SELECT count(*) FROM t_offer_dispatch WHERE deadline IS NULL"));
        var request = reply(issued, "ACCEPT");
        request.remove("issueSeq");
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

    @ParameterizedTest
    @ValueSource(strings = {"INTERVIEW", "WAIT_RESPONSE", "REJECTED", "PENDING_ARRIVAL", "ARRIVED"})
    void legacyOfferReplay(String stage) throws Exception {
        allowIssue();
        var request = command("legacy", application, seat);
        boolean draftOnly = stage.equals("INTERVIEW");
        boolean arrived = stage.equals("ARRIVED");
        boolean accepted = arrived || stage.equals("PENDING_ARRIVAL");
        var sent = draftOnly ? null : success(issue(request));
        var answer = accepted || stage.equals("REJECTED") ? reply(sent, accepted ? "ACCEPT" : "REJECT") : null;
        var receipt = answer == null ? null : success(respond(answer));
        if (arrived) {
            var view = success(detail(HR, sent.required("offerId").asLong()));
            success(submit(HR, "/offer/confirmArrival", arrival(sent, view)));
        }
        assertEquals(stage, db.queryForObject("SELECT stage FROM t_application WHERE application_id=?", String.class, application));
        assertEquals(arrived ? "FILLED" : draftOnly ? "OPEN" : "OCCUPIED",
                db.queryForObject("SELECT status FROM t_opening_seat WHERE seat_id=?", String.class, seat));
        assertEquals(draftOnly ? 0 : 1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL"));
        assertEquals(accepted ? 1 : 0, count("SELECT count(*) FROM t_onboarding"));
        assertEquals(arrived ? 1 : 0, count("SELECT count(*) FROM t_onboarding WHERE verified_at IS NOT NULL"));
        var before = legacySnapshot();
        verifyLegacyUpgrade(draftOnly);
        for (int i = 0; i < 2; i++) {
            if (draftOnly) {
                assertEquals(request, command("legacy", application, seat));
            } else {
                assertEquals(sent, success(issue(request)));
                if (answer != null) assertEquals(receipt, success(respond(answer)));
            }
            assertEquals(before, legacySnapshot());
        }
    }

    private void verifyLegacyUpgrade(boolean draftOnly) throws Exception {
        var copy=restoreSnapshot();
        assertTrue(copy.queryForObject("select current_database()",String.class).startsWith("copy_"));
        // Project only this disposable copy back to the pre-043 offer schema.
        copy.execute("""
                DROP TABLE t_onboarding_handoff,t_onboarding_event;
                ALTER TABLE t_onboarding DROP COLUMN requested_date,DROP COLUMN plan_confirmed,
                    DROP COLUMN material_revision,DROP COLUMN material_verified;
                ALTER TABLE t_offer_response DROP COLUMN issue_seq;
                DROP TABLE t_offer_followup,t_offer_dispatch;
                ALTER TABLE t_offer_issue DROP COLUMN approval_mode,DROP COLUMN approval_round;
                DROP TABLE t_offer_review_event,t_offer_review,t_offer_config_revision;
                ALTER TABLE t_offer_content DROP COLUMN terms_snapshot,DROP COLUMN author_id,
                    DROP COLUMN revision_request,DROP COLUMN draft_version;
                DELETE FROM t_menu WHERE menu_id=359;
                """);
        String facts="""
                SELECT jsonb_build_array(o,c.amount,c.currency,c.period,c.agreed_date,c.content_version,
                        i.issued_at,i.occupation_id,s,r.response_id,r.decision,r.responded_at,
                        b.onboarding_id,b.planned_date,b.actual_date,b.verified_at,b.verified_by)::text
                FROM t_offer o JOIN t_offer_content c USING(offer_id)
                LEFT JOIN t_offer_issue i ON i.offer_id=o.offer_id
                LEFT JOIN t_seat_occupation s ON s.occupation_id=i.occupation_id
                LEFT JOIN t_offer_response r ON r.offer_id=o.offer_id
                LEFT JOIN t_onboarding b ON b.offer_id=o.offer_id
                """;
        String prior=copy.queryForObject(facts,String.class);
        var folder=java.nio.file.Path.of("../database/migrations");
        try(var paths=java.nio.file.Files.list(folder)) {
            var migrations=paths.filter(path -> path.getFileName().toString().matches("04[3-8]_.*[.]sql")).sorted().toList();
            assertEquals(6,migrations.size());
            for(int pass=0;pass<2;pass++) {
                for(var migration:migrations) copy.execute(java.nio.file.Files.readString(migration));
                assertEquals(prior,copy.queryForObject(facts,String.class));
                assertEquals(draftOnly?0:1,copy.queryForObject("""
                        SELECT count(*) FROM t_offer_dispatch WHERE issue_seq=1 AND deadline IS NULL
                            AND approval_mode IS NULL AND approval_round IS NULL
                        """,Integer.class));
            }
        }
    }

    private String legacySnapshot() {
        return db.queryForObject("""
                SELECT jsonb_build_array(o,c,i,s,r,b)::text FROM t_offer o
                JOIN t_offer_content c USING (offer_id)
                LEFT JOIN t_offer_issue i ON i.offer_id=c.offer_id AND i.content_version=c.content_version
                LEFT JOIN t_seat_occupation s ON s.occupation_id=i.occupation_id
                LEFT JOIN t_offer_response r ON r.offer_id=i.offer_id
                LEFT JOIN t_onboarding b ON b.offer_id=r.offer_id
                WHERE o.application_id=?
                """, String.class, application);
    }

    private Map<String,Object> config(String code, String body) {
        var config = new HashMap<String,Object>(Map.of("companyId",company,"kind",body==null?"ITEM":"TEMPLATE",
                "code",code,"label",code,"revision",0,"enabled",true,"required",body==null,"visible",false));
        if (body==null) config.put("period","YEAR");
        else config.put("body",body);
        return config;
    }

    private void enableCatalog() {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,373),(43001,374),(43007,374)");
        bean(RecruitingApprovalProperties.class).getApprovals().get(0)
                .setConfigActions(List.of("TEMPLATE_QUERY","TEMPLATE_SAVE"));
    }

    private JsonNode history(long id) throws Exception {
        return success(perform(HR,get("/offer/history/{id}",id)));
    }

    @Test
    void versionedTemplate() throws Exception {
        enableCatalog();
        success(perform(MANAGER,get("/offer/config/{company}",company)));
        rejected(perform(HR,get("/offer/config/{company}",company)));
        success(perform(HR,get("/offer/catalog/{company}",company)));
        rejected(perform(HR,get("/offer/catalog/{company}",company+999)));
        var template = config("WELCOME","Welcome {title} at {location}");
        rejected(submit(HR,"/offer/config",template));
        rejected(submit(MANAGER,"/offer/config",config("BAD","{salary}")));
        success(submit(MANAGER,"/offer/config",template));
        rejected(submit(MANAGER,"/offer/config",template));
        var form = draft("first");
        form.put("templateCode","WELCOME");
        form.put("templateRevision",1);
        var first = success(save(form));
        long id = first.required("offerId").asLong();
        var original = history(id).get(0);
        assertTrue(original.path("snapshot").path("body").asText().startsWith("Welcome "));
        template.put("revision",1);
        template.put("body","New {department}");
        success(submit(MANAGER,"/offer/config",template));
        assertEquals(first,success(save(form)));
        form.put("requestId","second");
        rejected(save(form));
        form.putAll(Map.of("draftVersion",1,"contentVersion",1,"reviseOfferId",id,"templateRevision",2,"amount","123.45"));
        var second = success(save(form));
        assertEquals(2,second.required("contentVersion").asInt());
        assertEquals(second,success(save(form)));
        form.put("requestId","stale");
        rejected(save(form));
        template.put("revision",2);
        template.put("enabled",false);
        success(submit(MANAGER,"/offer/config",template));
        var inactive = draft("inactive");
        inactive.put("templateCode","WELCOME");
        inactive.put("templateRevision",2);
        rejected(save(inactive));
        assertEquals(original,history(id).get(1));
        assertEquals("123.45",history(id).get(0).required("amount").asText());
        allowIssue();
        var issue = new HashMap<String,Object>(Map.of("offerId",id,"ruleVersion","v1","requestId","issued",
                "expectedVersion",2,"contentVersion",1));
        rejected(issue(issue));
        issue.put("contentVersion",2);
        assertEquals(2,success(issue(issue)).required("contentVersion").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?", owner.required("assignmentId").asLong());
        var redacted = history(id);
        hidden(redacted);
        assertFalse(redacted.toString().contains("123.45"));
        assertTrue(redacted.findValues("snapshot").isEmpty());
        rejected(perform(BACKUP,get("/offer/history/{id}",id)));
    }

    @Test
    void structuredTerms() throws Exception {
        enableCatalog();
        var config = config("BONUS",null);
        success(submit(MANAGER,"/offer/config",config));
        var form = draft("bonus");
        rejected(save(form));
        var item = new HashMap<String,Object>(Map.of("code","BONUS","revision",1,"amount","420.10","currency","EUR","period","YEAR"));
        form.put("items",List.of(item));
        for (var bad : Map.of("currency","USD","period","MONTH","amount","-1","revision",2).entrySet()) {
            var original = item.put(bad.getKey(),bad.getValue());
            rejected(save(form));
            item.put(bad.getKey(),original);
        }
        counts(0);
        var id = success(save(form)).required("offerId").asLong();
        assertEquals("420.10",history(id).get(0).path("snapshot").path("items").get(0).required("amount").asText());
        item.put("amount","999");
        rejected(save(form));
        counts(1);
        allowIssue();
        success(issue(Map.of("offerId",id,"expectedVersion",1,"contentVersion",1,"requestId","send","ruleVersion","v1")));
        var offer = bean(org.openats.modules.application.api.OnlineOffer.class).current(application);
        assertTrue(offer.items().isEmpty());
    }

    @Test
    void concurrentRevisionAndCandidateProjection() throws Exception {
        enableCatalog();
        var bonus = config("BONUS",null);
        bonus.put("visible",true);
        success(submit(MANAGER,"/offer/config",bonus));
        success(submit(MANAGER,"/offer/config",config("WELCOME","Welcome {title}")));
        var form = draft("first");
        form.put("items",List.of(Map.of("code","BONUS","revision",1,"amount","28.15","currency","EUR","period","YEAR")));
        long id = success(save(form)).required("offerId").asLong();
        form.putAll(Map.of("requestId","second","reviseOfferId",id,"draftVersion",1,"contentVersion",1,
                "templateCode","WELCOME","templateRevision",1));
        var other = new HashMap<>(form);
        other.put("requestId","different");
        var replies = concurrently(() -> save(form), () -> save(other));
        assertEquals(1,replies.stream().filter(r -> r.required("code").asInt()==0).count());
        assertEquals(2,history(id).size());
        allowIssue();
        success(issue(Map.of("offerId",id,"expectedVersion",2,"contentVersion",2,"requestId","send","ruleVersion","v1")));
        var offer = bean(org.openats.modules.application.api.OnlineOffer.class).current(application);
        assertEquals("Welcome "+offer.title(),offer.body());
        assertEquals("28.15",offer.items().get(0).amount());
        assertEquals(2L,offer.contentVersion());
        other.putAll(Map.of("requestId","after","draftVersion",3,"contentVersion",2));
        rejected(save(other));
    }

    @Test
    void migrationPreservesQuote() throws Exception {
        var sent = issued("legacy-migration");
        long id = sent.required("offerId").asLong();
        String sql = java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/043_offer_terms.sql"));
        db.execute("DROP TABLE t_offer_config_revision");
        db.execute("ALTER TABLE t_offer_content DROP COLUMN terms_snapshot, DROP COLUMN author_id, DROP COLUMN revision_request, DROP COLUMN draft_version");
        db.execute(sql);
        var snapshot = legacySnapshot();
        db.execute(sql);
        assertEquals(snapshot,legacySnapshot());
        assertEquals(AMOUNT,history(id).get(0).required("amount").asText());
        assertFalse(history(id).get(0).hasNonNull("snapshot"));
        success(respond(reply(sent,"ACCEPT")));
        responseFacts(true);
    }

    private JsonNode reviewer(long employee) throws Exception {
        var form = grant(company,"r11-"+employee);
        form.put("employeeId",employee);
        form.remove("departmentId");
        form.put("roleCode","R11");
        form.put("actions",List.of("OFFER_APPROVE"));
        form.put("fields",List.of("SALARY"));
        return success(send(MANAGER,"grant",form));
    }

    private JsonNode reviews(long actor) throws Exception {
        return perform(actor,get("/offer/myReviews/{company}",company));
    }

    @Test
    void submitAndTransferReview() throws Exception {
        var sql = java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/044_offer_review.sql"));
        db.execute(sql);
        db.execute(sql);
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43007,359)");
        var approval = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        var actions = new java.util.ArrayList<>(approval.getActions());
        actions.add("OFFER_APPROVE");
        approval.setActions(actions);
        approval.setApproverEmployeeIds(List.of(HR,BACKUP,OTHER));
        var self = reviewer(HR);
        var send = command("review",application,seat);
        long id = (Long)send.get("offerId");
        var rule = rule(WEST,"v1");
        rule.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(rule));
        rejected(issue(send));
        assertEquals("UNMAPPED",success(perform(HR,get("/offer/reviewOptions/{id}",id))).path("mode").asText());
        rule.setApprovalMode("SINGLE");
        rejected(issue(send));
        rejected(perform(BACKUP,get("/offer/reviewOptions/{id}",id)));
        var options = success(perform(HR,get("/offer/reviewOptions/{id}",id)));
        assertEquals(0,options.required("reviewers").size());
        var form = new HashMap<>(send);
        form.putAll(Map.of("roundNo",0,"taskVersion",0,"reason","verify","reviewerAssignment",self.required("assignmentId").asLong()));
        rejected(submit(HR,"/offer/submitReview",form));
        var badGrant = grant(company,"review-no-salary");
        badGrant.putAll(Map.of("employeeId",BACKUP,"roleCode","R11","actions",List.of("OFFER_APPROVE"),"fields",List.of()));
        rejected(send(MANAGER,"grant",badGrant));
        var first = reviewer(BACKUP);
        var second = reviewer(OTHER);
        form.put("reviewerAssignment",first.required("assignmentId").asLong());
        rejected(submit(OTHER,"/offer/submitReview",form));
        long assignment = first.required("assignmentId").asLong();
        db.update("UPDATE t_recruiting_assignment SET department_id=? WHERE assignment_id=?",EAST,assignment);
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("UPDATE t_recruiting_assignment SET department_id=NULL WHERE assignment_id=?",assignment);
        db.update("UPDATE t_offer_content SET author_id=? WHERE offer_id=?",BACKUP,id);
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("UPDATE t_offer_content SET author_id=? WHERE offer_id=?",HR,id);
        db.update("DELETE FROM t_role_menu WHERE role_id=43007 AND menu_id=359");
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,359)");
        assertEquals(0,count("SELECT count(*) FROM t_offer_review"));
        var parallel = concurrently(() -> submit(HR,"/offer/submitReview",form), () -> submit(HR,"/offer/submitReview",form));
        var receipt = success(parallel.get(0));
        assertEquals(receipt,success(parallel.get(1)));
        assertEquals(receipt,success(submit(HR,"/offer/submitReview",form)));
        assertEquals(1,success(reviews(BACKUP)).size());
        hidden(success(reviews(BACKUP)));
        var path = "/offer/review/{id}/{round}/{version}";
        assertEquals(AMOUNT,success(perform(BACKUP,get(path,id,1,1))).required("amount").asText());
        rejected(perform(OTHER,get(path,id,1,1)));
        assertEquals(0,success(reviews(OTHER)).size());
        assertEquals(0,success(reviews(HR)).size());
        form.putAll(Map.of("roundNo",1,"taskVersion",1,"requestId","move","reviewerAssignment",second.required("assignmentId").asLong()));
        assertEquals(2,success(submit(HR,"/offer/submitReview",form)).required("taskVersion").asInt());
        assertEquals(0,success(reviews(BACKUP)).size());
        rejected(perform(BACKUP,get(path,id,1,1)));
        rejected(perform(BACKUP,get(path,id,1,2)));
        rejected(perform(OTHER,get(path,id,1,1)));
        assertEquals(AMOUNT,success(perform(OTHER,get(path,id,1,2))).required("amount").asText());
        form.put("requestId","stale");
        rejected(submit(HR,"/offer/submitReview",form));
        assertEquals(2,count("SELECT count(*) FROM t_offer_review_event"));
        success(send(MANAGER,"revoke",revoke(second,"remove-reviewer")));
        rejected(reviews(OTHER));
        rejected(perform(OTHER,get(path,id,1,2)));
        rule.setApprovalMode("EXEMPT");
        rejected(issue(send));
        var update = draft("replace");
        update.putAll(Map.of("reviseOfferId",id,"draftVersion",1,"contentVersion",1));
        success(save(update));
        assertEquals(1,count("SELECT count(*) FROM t_offer_review WHERE status='SUPERSEDED'"));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
    }

    private long enableReview() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43007,359)");
        var approval = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        var actions = new java.util.ArrayList<>(approval.getActions());
        actions.add("OFFER_APPROVE");
        approval.setActions(actions);
        approval.setApproverEmployeeIds(List.of(BACKUP));
        allowIssue();
        bean(OfferProperties.class).getRules().get(0).setApprovalMode("SINGLE");
        return reviewer(BACKUP).required("assignmentId").asLong();
    }

    private Map<String,Object> requestReview(Map<String,Object> issue,long reviewer) throws Exception {
        var form = new HashMap<>(issue);
        form.putAll(Map.of("roundNo",0,"taskVersion",0,"reason","verify","reviewerAssignment",reviewer));
        var task = success(submit(HR,"/offer/submitReview",form));
        return new HashMap<>(Map.of("decision","APPROVED","offerId",issue.get("offerId"),"contentVersion",1,
                "taskVersion",1,"roundNo",task.required("roundNo").asInt(),"ruleVersion","v1","requestId","decision"));
    }

    @Test
    void approvalDecision() throws Exception {
        var sql = java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/045_offer_decision.sql"));
        db.execute(sql);
        db.execute(sql);
        long reviewer = enableReview();
        var send = command("approved",application,seat);
        var decision = requestReview(send,reviewer);
        var query = Map.of("companyId",company,"scope","MINE","kind","OFFER","pageNum",1,"pageSize",10);
        var page = success(submit(BACKUP,"/workbench/queryPage",query));
        assertEquals(1,page.required("total").asInt());
        hidden(page);
        rejected(submit(HR,"/offer/decide",decision));
        var denied = new HashMap<>(decision);
        denied.put("decision","RETURNED");
        rejected(submit(BACKUP,"/offer/decide",denied));
        var receipt = success(submit(BACKUP,"/offer/decide",decision));
        assertEquals(receipt,success(submit(BACKUP,"/offer/decide",decision)));
        denied.put("reason","different");
        rejected(submit(BACKUP,"/offer/decide",denied));
        assertEquals(0,success(submit(BACKUP,"/workbench/queryPage",query)).required("total").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?",reviewer);
        rejected(issue(send));
        db.update("UPDATE t_recruiting_assignment SET fields='SALARY' WHERE assignment_id=?",reviewer);
        var policy = bean(OfferProperties.class).getRules().get(0);
        policy.setVersion("v2");
        send.put("ruleVersion","v2");
        rejected(issue(send));
        policy.setVersion("v1");
        send.put("ruleVersion","v1");
        success(issue(send));
        assertEquals(1,count("SELECT count(*) FROM t_offer_issue WHERE approval_mode='SINGLE' AND approval_round=1"));
    }

    @Test
    void approvalRaceAndRevision() throws Exception {
        var send = command("round",application,seat);
        var approve = requestReview(send,enableReview());
        var reject = new HashMap<>(approve);
        reject.putAll(Map.of("decision","RETURNED","requestId","reject","reason","revise"));
        var replies = concurrently(() -> submit(BACKUP,"/offer/decide",approve), () -> submit(BACKUP,"/offer/decide",reject));
        assertEquals(1,replies.stream().filter(v -> v.required("code").asInt()==0).count());
        assertEquals(1,count("SELECT count(*) FROM t_offer_review_event WHERE decision IS NOT NULL"));
        var revision = draft("revision");
        revision.putAll(Map.of("reviseOfferId",send.get("offerId"),"draftVersion",1,"contentVersion",1,"amount","400"));
        success(save(revision));
        send.putAll(Map.of("expectedVersion",2,"contentVersion",2));
        rejected(issue(send));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
    }

    @Test
    void competingApprovals() throws Exception {
        long reviewer = enableReview();
        long other = register("second");
        advance(other,"move-second");
        var a = command("first",application,seat);
        var b = command("second",other,seat);
        for (var send : List.of(a,b)) success(submit(BACKUP,"/offer/decide",requestReview(send,reviewer)));
        contest(a,b);
    }

    @Test
    void legacyTerminalEdges() {
        assertEquals(List.of("ACCEPT", "ARRIVE", "REJECT"), db.queryForList("""
                SELECT edge->>'action' FROM jsonb_array_elements(openats_initial_flow()->'edges') edge
                WHERE edge->>'from' IN ('WAIT_RESPONSE','PENDING_ARRIVAL') ORDER BY 1
                """, String.class));
    }

}
