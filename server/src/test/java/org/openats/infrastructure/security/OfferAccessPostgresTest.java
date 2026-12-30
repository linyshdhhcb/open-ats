package org.openats.infrastructure.security;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class OfferAccessPostgresTest extends OfferPostgresFixture {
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
        for (String missing : List.of("visitId","flowVersion","both")) {
            var incomplete = draft("incomplete");
            if (!missing.equals("flowVersion")) incomplete.remove("visitId");
            if (!missing.equals("visitId")) incomplete.remove("flowVersion");
            rejected(save(incomplete));
            counts(0);
        }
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

    @ParameterizedTest
    @ValueSource(strings = {"INTERVIEW", "WAIT_RESPONSE", "REJECTED", "PENDING_ARRIVAL", "ARRIVED"})
    void replayAfterSnapshot(String stage) throws Exception {
        allowIssue();
        var request = command("snapshot", application, seat);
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
        var before = offerSnapshot();
        verifyCurrentSnapshot();
        for (int i = 0; i < 2; i++) {
            if (draftOnly) {
                assertEquals(request, command("snapshot", application, seat));
            } else {
                assertEquals(sent, success(issue(request)));
                if (answer != null) assertEquals(receipt, success(respond(answer)));
            }
            assertEquals(before, offerSnapshot());
        }
    }

    @Test
    void currentQuoteSurvivesRestoreAndReply() throws Exception {
        var sent = issued("snapshot-quote");
        long id = sent.required("offerId").asLong();
        var snapshot = offerSnapshot();
        verifyCurrentSnapshot();
        assertEquals(snapshot,offerSnapshot());
        assertEquals(AMOUNT,history(id).get(0).required("amount").asText());
        success(respond(reply(sent,"ACCEPT")));
        responseFacts(true);
    }

    @Test
    void terminalEdges() {
        assertEquals(List.of("ACCEPT", "ARRIVE", "REJECT"), db.queryForList("""
                SELECT edge->>'action' FROM jsonb_array_elements(openats_initial_flow()->'edges') edge
                WHERE edge->>'from' IN ('WAIT_RESPONSE','PENDING_ARRIVAL') ORDER BY 1
                """, String.class));
    }
}
