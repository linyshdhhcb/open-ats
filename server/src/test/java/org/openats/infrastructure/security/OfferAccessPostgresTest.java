package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T07. The current owner can draft, but salary write does not grant salary read. */
class OfferAccessPostgresTest extends RecruitingPostgresFixture {
    private static final List<String> ACTIONS = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "OFFER_CREATE", "OFFER_READ", "SALARY_WRITE");
    private static final String AMOUNT = "9876543210.12";
    private long company;
    private long opening;
    private long application;
    private long seat;
    private JsonNode owner;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43007,'Draft','draft')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43007,321),(43007,322),(43007,331),(43007,332),(43007,341),(43007,342),
                (43007,361),(43007,362),(43007,363)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43007,41003),(43007,41007),(43007,41008)
                """);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, BACKUP));
        approved.setActions(ACTIONS);
        approved.setFields(List.of("SALARY"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER))));
        company = initialize().required("companyId").asLong();
        owner = assign(HR);
        assign(BACKUP);
        var job = job("opening");
        opening = job.required("openingId").asLong();
        seat = job.required("seatIds").required(0).asLong();
        application = register("candidate");
        success(submit(HR, "/application/advance", Map.of("applicationId", application, "requestId", "move",
                "expectedVersion", 1, "targetStage", "INTERVIEW")));
    }

    @AfterEach
    void cleanOffers() {
        bean(OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_offer_content", "DELETE FROM t_offer", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening",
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
        return success(submit(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "Initial", "ownerEmployeeId", HR, "seatCount", 1,
                "targetDate", "2035-03-10", "requestId", key)));
    }

    private long register(String key) throws Exception {
        var form = Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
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
}
