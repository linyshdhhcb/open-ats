package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class OfferIssueAccessPostgresTest extends OfferPostgresFixture {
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
}
