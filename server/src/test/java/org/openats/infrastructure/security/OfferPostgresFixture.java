package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T07–T09. Draft, issue, offline decisions, disposition and salary grants are independent. */
abstract class OfferPostgresFixture extends RecruitingPostgresFixture {
    protected static final List<String> ACTIONS = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "OFFER_CREATE", "OFFER_READ", "SALARY_WRITE", "OFFER_ISSUE",
            "OPENING_FREEZE_SEAT", "OPENING_UNFREEZE_SEAT", "OPENING_CLOSE",
            "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "ONBOARD_EXPORT", "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
    protected static final String AMOUNT = "9876543210.12";
    protected long company;
    protected long opening;
    protected long application;
    protected long seat;
    protected JsonNode owner;
    protected long backupAssignment;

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

    protected void advance(long id, String key) throws Exception {
        long visit = db.queryForObject("SELECT visit_id FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL", Long.class,id);
        success(submit(HR, "/application/advance", Map.of("applicationId", id, "requestId", key,
                "flowVersion", 1, "visitId", visit, "expectedVersion", 1, "targetStage", "INTERVIEW")));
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

    protected JsonNode assign(long employee) throws Exception {
        var grant = grant(company, "grant-" + employee);
        grant.put("employeeId", employee);
        grant.put("actions", ACTIONS);
        grant.put("fields", List.of("SALARY"));
        return success(send(MANAGER, "grant", grant));
    }

    protected JsonNode submit(long actor, String path, Map<String, ?> body) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    protected JsonNode job(String key) throws Exception {
        return job(key, 1);
    }

    protected JsonNode job(String key, int seats) throws Exception {
        return success(submit(HR, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "Initial", "ownerEmployeeId", HR, "seatCount", seats,
                "targetDate", "2035-03-10", "requestId", key)));
    }

    protected long register(String key) throws Exception {
        return register(key, opening);
    }

    protected long register(String key, long job) throws Exception {
        var form = Map.of("openingId", job, "requestId", key, "name", "Fixture Candidate",
                "email", key + "@example.invalid", "resumeText", "Private applicant text", "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "intent", "appliedDate", "2025-01-02", "precision", "DATE");
        return success(submit(HR, "/application/register", form)).required("applicationId").asLong();
    }

    protected Map<String, Object> draft(String key) {
        return draft(key,application);
    }

    protected Map<String, Object> draft(String key, long id) {
        Long visit = db.queryForObject("""
                SELECT visit_id FROM t_stage_visit WHERE application_id=? AND stage='INTERVIEW'
                ORDER BY visit_id DESC LIMIT 1
                """,Long.class,id);
        return new HashMap<>(Map.of("applicationId", id, "expectedVersion", 2, "seatId", seat,
                "visitId", visit, "flowVersion", 1,
                "amount", AMOUNT, "currency", "EUR", "period", "YEAR", "agreedDate", "2035-03-12", "requestId", key));
    }

    protected JsonNode save(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/create", form);
    }

    protected JsonNode detail(long actor, long id) throws Exception {
        return perform(actor, get("/offer/detail/{id}", id));
    }

    protected JsonNode page(long actor, long scope) throws Exception {
        return submit(actor, "/offer/queryPage", Map.of("companyId", scope, "pageNum", 1, "pageSize", 10));
    }

    protected void hidden(JsonNode reply) {
        assertTrue(reply.findValues("amount").isEmpty());
        assertFalse(reply.toString().contains(AMOUNT));
    }

    protected void rejected(JsonNode reply) {
        assertNotEquals(0, reply.required("code").asInt());
        hidden(reply);
    }

    protected void counts(int drafts) {
        assertEquals(drafts, count("SELECT count(*) FROM t_offer"));
        assertEquals(drafts, count("SELECT count(*) FROM t_offer_content"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_seat WHERE status <> 'OPEN'"));
        assertEquals("INTERVIEW", db.queryForObject(
                "SELECT stage FROM t_application WHERE application_id=?", String.class, application));
    }

    protected JsonNode inventory(long job) throws Exception {
        var row = success(perform(HR, get("/opening/detail/{id}", job)));
        assertEquals(row.required("effectiveCount").asInt(), row.required("idleCount").asInt()
                + row.required("waitingResponseCount").asInt() + row.required("pendingArrivalCount").asInt()
                + row.required("pendingReleaseCount").asInt() + row.required("arrivedCount").asInt());
        return row;
    }

    protected Map<String, Object> freeze(JsonNode job, int index, String request) {
        var item = job.required("seats").required(index);
        var form = new HashMap<String, Object>(Map.of("openingId", job.required("openingId").asLong(),
                "seatId", item.required("seatId").asLong(), "periodId", job.required("periodId").asLong(),
                "expectedVersion", job.required("version").asLong(), "expectedSeatVersion", item.required("version").asLong(),
                "reason", "Budget check", "requestId", request));
        if (item.hasNonNull("freezeId")) form.put("freezeId", item.required("freezeId").asLong());
        return form;
    }

    protected OfferProperties.Rule rule(long department, String version) {
        var rule = new OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(department);
        rule.setVersion(version);
        return rule;
    }

    protected void allowIssue() {
        var active = rule(WEST, "v1");
        active.setApprovalMode("EXEMPT");
        active.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(active));
    }

    protected Map<String, Object> command(String key, long applicant, long targetSeat) throws Exception {
        var form = draft("draft-" + key,applicant);
        form.put("seatId", targetSeat);
        long id = success(save(form)).required("offerId").asLong();
        return new HashMap<>(Map.of("offerId", id, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "issue-" + key));
    }

    protected JsonNode issue(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/issue", form);
    }

    protected void facts(int issued, int drafts) {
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

    protected void contest(Map<String, Object> first, Map<String, Object> second) throws Exception {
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

    protected JsonNode portalAction(String action,String session,Map<String,?> body) throws Exception {
        var request=post("/portal/"+action).contentType(MediaType.APPLICATION_JSON)
                .header("X-Portal-Session",session).content(json.writeValueAsBytes(body));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    protected JsonNode issued(String key) throws Exception {
        allowIssue();
        return success(issue(command(key, application, seat)));
    }

    protected Map<String, Object> action(JsonNode issue, int version, String key) {
        return new HashMap<>(Map.of("offerId", issue.required("offerId").asLong(),
                "occupationId", issue.required("occupationId").asLong(), "contentVersion", 1,
                "expectedVersion", version, "requestId", key, "evidence", "Fixture verification"));
    }

    protected Map<String, Object> reply(JsonNode issued, String decision) {
        var result = action(issued, 2, "reply-" + decision);
        result.put("decision", decision);
        result.put("issueSeq",1);
        result.put("respondedAt", issued.required("issuedAt").asText());
        return result;
    }

    protected JsonNode respond(Map<String, ?> form) throws Exception {
        return submit(HR, "/offer/respondOffline", form);
    }

    protected Map<String, Object> release(JsonNode issued, JsonNode view) {
        var body = action(issued, view.required("version").asInt(), "release");
        body.put("responseId", view.required("responseId").asLong());
        body.put("revoked", true);
        return body;
    }

    protected Map<String, Object> arrival(JsonNode issued, JsonNode view) {
        var body = action(issued, 3, "arrival");
        body.put("onboardingId", view.required("onboardingId").asLong());
        body.put("actualDate", Instant.parse(issued.required("issuedAt").asText())
                .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        return body;
    }

    protected JsonNode filtered(long actor, String status) throws Exception {
        return success(submit(actor, "/offer/queryPage", Map.of("companyId", company, "pageNum", 1,
                "pageSize", 10, "workStatus", status)));
    }

    protected void responseFacts(boolean accepted) {
        assertEquals(1, count("SELECT count(*) FROM t_offer_response"));
        assertEquals(accepted ? 1 : 0, count("SELECT count(*) FROM t_onboarding"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        assertEquals(1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL"));
        assertEquals(accepted ? "PENDING_ARRIVAL" : "REJECTED",
                db.queryForObject("SELECT stage FROM t_application WHERE application_id=?", String.class, application));
        assertEquals(accepted ? "ACCEPTED" : "REJECTED", db.queryForObject("SELECT status FROM t_offer", String.class));
    }

    // Hold the first transaction open until PostgreSQL observes the other connection waiting.
    protected JsonNode orderedRace(Callable<JsonNode> first, Callable<JsonNode> second) throws Exception {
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

    protected void verifyCurrentSnapshot() throws Exception {
        var copy = restoreSnapshot();
        assertTrue(copy.queryForObject("select current_database()",String.class).startsWith("copy_"));
        for (String table : List.of("t_offer", "t_offer_content", "t_offer_issue", "t_offer_dispatch",
                "t_offer_response", "t_onboarding", "t_seat_occupation", "t_application", "t_stage_visit")) {
            String facts = "SELECT jsonb_agg(to_jsonb(t) ORDER BY to_jsonb(t))::text FROM " + table + " t";
            assertEquals(db.queryForObject(facts,String.class),copy.queryForObject(facts,String.class),table);
        }
    }

    protected String offerSnapshot() {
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

    protected Map<String,Object> config(String code, String body) {
        var config = new HashMap<String,Object>(Map.of("companyId",company,"kind",body==null?"ITEM":"TEMPLATE",
                "code",code,"label",code,"revision",0,"enabled",true,"required",body==null,"visible",false));
        if (body==null) config.put("period","YEAR");
        else config.put("body",body);
        return config;
    }

    protected void enableCatalog() {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,373),(43001,374),(43007,374)");
        bean(RecruitingApprovalProperties.class).getApprovals().get(0)
                .setConfigActions(List.of("TEMPLATE_QUERY","TEMPLATE_SAVE"));
    }

    protected JsonNode history(long id) throws Exception {
        return success(perform(HR,get("/offer/history/{id}",id)));
    }

    protected JsonNode reviewer(long employee) throws Exception {
        var form = grant(company,"r11-"+employee);
        form.put("employeeId",employee);
        form.remove("departmentId");
        form.put("roleCode","R11");
        form.put("actions",List.of("OFFER_APPROVE"));
        form.put("fields",List.of("SALARY"));
        return success(send(MANAGER,"grant",form));
    }

    protected JsonNode reviews(long actor) throws Exception {
        return perform(actor,get("/offer/myReviews/{company}",company));
    }

    protected long enableReview() throws Exception {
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

    protected Map<String,Object> requestReview(Map<String,Object> issue,long reviewer) throws Exception {
        var form = new HashMap<>(issue);
        form.putAll(Map.of("roundNo",0,"taskVersion",0,"reason","verify","reviewerAssignment",reviewer));
        var task = success(submit(HR,"/offer/submitReview",form));
        return new HashMap<>(Map.of("decision","APPROVED","offerId",issue.get("offerId"),"contentVersion",1,
                "taskVersion",1,"roundNo",task.required("roundNo").asInt(),"ruleVersion","v1","requestId","decision"));
    }

    protected void checkRestore() throws Exception {
        var copy=restoreSnapshot();
        for (String table:List.of("t_offer","t_offer_review","t_offer_review_event","t_offer_content",
                "t_offer_issue","t_offer_response","t_offer_dispatch","t_offer_followup","t_onboarding",
                "t_onboarding_event","t_onboarding_handoff","t_seat_occupation","t_recruiting_assignment","t_role_menu")) {
            String sql="SELECT md5(coalesce(string_agg(v,',' ORDER BY v),'')) FROM (SELECT to_jsonb(t)::text v FROM "+table+" t) s";
            assertEquals(db.queryForObject(sql,String.class),copy.queryForObject(sql,String.class),table);
        }
    }
}
