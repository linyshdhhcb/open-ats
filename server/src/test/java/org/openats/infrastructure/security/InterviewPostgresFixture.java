package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T06. Real staff sessions with a disposable company and a second scope. */
abstract class InterviewPostgresFixture extends RecruitingPostgresFixture {
    protected static final List<String> OWNER = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
    protected static final String ACTUAL = "2025-11-02T05:40:00Z";
    protected static final String NOTE = "Private interviewer conclusion";
    protected long company;
    protected long opening;
    protected long application;
    protected JsonNode interviewer;
    protected JsonNode owner;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43006,'Intake','intake')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43006,370),(43006,321),(43006,322),(43006,323),(43006,331),(43006,332),(43006,341),(43006,342),
                (43006,351),(43006,352),(43006,353)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43006,41003),(43006,41004),(43006,41008)
                """);
        startSession(OTHER);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP, WILDCARD));
        approved.setManagerEmployeeIds(List.of(WILDCARD));
        approved.setInterviewerEmployeeIds(List.of(HR, OTHER, BACKUP));
        var actions = new java.util.ArrayList<>(OWNER);
        actions.addAll(List.of("INTERVIEW_RESULT","OPENING_REASSIGN"));
        approved.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER))));
        company = initialize().required("companyId").asLong();
        var assignment = grant(company, "owner");
        assignment.put("actions", OWNER);
        assignment.put("fields", List.of());
        owner = success(send(MANAGER, "grant", assignment));
        interviewer = grantInterviewer(OTHER, false);
        grantInterviewer(BACKUP, true);
        opening = create(HR).required("openingId").asLong();
        application = candidate("intake");
    }

    protected JsonNode grantInterviewer(long employee, boolean attendance) throws Exception {
        var assignment = grant(company, "interviewer-" + employee);
        assignment.put("roleCode", "R09");
        assignment.put("employeeId", employee);
        assignment.put("fields", List.of());
        assignment.put("actions", attendance ? List.of("INTERVIEW_RESULT", "INTERVIEW_ATTENDANCE")
                : List.of("INTERVIEW_RESULT"));
        return success(send(MANAGER, "grant", assignment));
    }

    @AfterEach
    void cleanInterviews() {
        db.batchUpdate("DELETE FROM t_interview_invite_batch","DELETE FROM t_interview_invite_item",
                "DELETE FROM t_portal_access");
        db.batchUpdate("DELETE FROM t_interview_receipt", "DELETE FROM t_interview_evaluation",
                "DELETE FROM t_interview_participation", "DELETE FROM t_interview", "DELETE FROM t_form_revision", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43006", "DELETE FROM t_role_menu WHERE role_id=43006",
                "DELETE FROM t_role WHERE role_id=43006");
    }

    protected JsonNode submit(long actor, String path, Map<String, ?> input) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    protected JsonNode create(long owner) throws Exception {
        return success(submit(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "create-" + owner)));
    }

    protected long candidate(String key) throws Exception {
        var form = Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
                "email", "private@example.invalid", "resumeText", "Confidential", "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "intent", "appliedDate", "2025-01-02", "precision", "DATE");
        var registered = success(submit(HR, "/application/register", form));
        long id = registered.required("applicationId").asLong();
        success(submit(HR, "/application/advance", Map.of("applicationId", id, "requestId", key,
                "flowVersion", registered.required("flowVersion").asInt(), "visitId", registered.required("visitId").asLong(),
                "expectedVersion", 1, "targetStage", "INTERVIEW")));
        return id;
    }

    protected Map<String, Object> plan(long person) {
        return plan(person, application);
    }

    protected Map<String, Object> plan(long person, long app) {
        var visit = db.queryForMap("SELECT visit_id,flow_version FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL",app);
        var form = new HashMap<String,Object>(Map.of("applicationId", app, "expectedVersion", 2,
                "interviewerEmployeeId", person, "startLocal", "2025-11-02T01:30:00",
                "endLocal", "2025-11-02T01:45:00", "zoneId", "America/New_York",
                "startOffset", "-04:00", "endOffset", "-05:00", "location", "West", "requestId", "plan"));
        form.put("flowVersion", visit.get("flow_version"));
        form.put("visitId", visit.get("visit_id"));
        return form;
    }

    protected JsonNode futureRound(long app, int round, int day) throws Exception {
        var form = plan(OTHER);
        form.put("applicationId", app);
        form.put("roundNo", round);
        form.put("flowVersion", 1);
        form.put("visitId", db.queryForObject("SELECT visit_id FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL",
                Long.class, app));
        form.put("requestId", "arrange-" + app + "-" + round);
        form.put("zoneId", "Asia/Shanghai");
        String date = "2038-10-%02d".formatted(day);
        form.put("startLocal", date + "T10:00:00");
        form.put("endLocal", date + "T11:00:00");
        form.remove("startOffset");
        form.remove("endOffset");
        form.put("alternatives", List.of(date + "T13:00:00"));
        return success(schedule(form));
    }

    protected static final String INVITATION = "/interview/invitation/";

    protected void enableInvitations() {
        reset(bean(JavaMailSender.class));
        db.update("INSERT INTO t_role_menu (role_id,menu_id) VALUES(43006,319)");
        db.update("UPDATE t_recruiting_assignment SET fields='CONTACT' WHERE employee_id=? AND company_id=?",HR,company);
        seedPortalSession();
        db.update("UPDATE t_portal_access SET verified_at=clock_timestamp() WHERE application_id=?",application);
        consent("GRANT");
    }

    protected void consent(String action) {
        db.update("""
            INSERT INTO t_portal_event (access_id,action,purpose,notice_version)
            SELECT access_id,?,'INTERVIEW_CONTACT','INTERVIEW-1' FROM t_portal_access WHERE application_id=?
            """,action,application);
    }

    protected Map<String,Object> confirmation(String request, Long... ids) throws Exception {
        var preview = success(submit(HR,INVITATION+"preview",Map.of("companyId",company,"interviewIds",List.of(ids))));
        assertFalse(preview.toString().contains("round@example.invalid"));
        var selections = new java.util.ArrayList<Map<String,Object>>();
        for (int i=0; i<ids.length; i++) {
            var visible = preview.required("items").get(i);
            var selection = new HashMap<String,Object>(Map.of("interviewId",ids[i]));
            if (visible.hasNonNull("snapshot")) selection.put("snapshot",visible.get("snapshot").asText());
            selections.add(selection);
        }
        return new HashMap<>(Map.of("companyId",company,"requestId",request,"items",selections,
                "templateVersion",preview.required("templateVersion").asText()));
    }

    protected JsonNode change(long actor, JsonNode receipt, long version, String action, Map<String, ?> time) throws Exception {
        var command = new HashMap<String,Object>(time);
        command.put("participationId", receipt.required("participationId").asLong());
        command.put("expectedVersion", version);
        command.put("action", action);
        return submit(actor, "/interview/arrangement", command);
    }

    protected JsonNode portal(String action, Map<String, ?> body) throws Exception {
        var request = post("/portal/" + action).contentType(MediaType.APPLICATION_JSON)
                .header("X-Portal-Session", "round-fixture").content(json.writeValueAsBytes(body));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    protected JsonNode schedule(Map<String, Object> command) throws Exception {
        return submit(HR, "/interview/schedule", command);
    }

    protected JsonNode result(long actor, Map<String, ?> command) throws Exception {
        return submit(actor, "/interview/result", command);
    }

    protected Map<String, Object> attendance(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "attend",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", ACTUAL));
    }

    protected Map<String, Object> evaluation(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "rate",
                "operation", "EVALUATION", "score", 4, "conclusion", NOTE));
    }

    protected JsonNode page(long actor, long scope) throws Exception {
        return submit(actor, "/interview/queryPage", Map.of("companyId", scope, "pageNum", 1, "pageSize", 10));
    }

    protected JsonNode row(long actor) throws Exception {
        var visible = success(page(actor, company));
        assertEquals(1, visible.required("total").asInt());
        assertEquals(1, visible.required("list").size());
        assertFalse(visible.toString().contains("private@example.invalid"));
        return visible.required("list").get(0);
    }

    protected void rejected(JsonNode reply) {
        assertNotEquals(0, reply.required("code").asInt());
    }

    protected void counts(int sessions, int evaluations, int receipts) {
        assertEquals(sessions, count("SELECT count(*) FROM t_interview"));
        assertEquals(sessions, count("SELECT count(*) FROM t_interview_participation"));
        assertEquals(evaluations, count("SELECT count(*) FROM t_interview_evaluation"));
        assertEquals(receipts, count("SELECT count(*) FROM t_interview_receipt"));
    }

    protected void seedPortalSession() {
        db.update("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,session_hash,session_until)
                VALUES(?,?,'round@example.invalid',repeat('a',64),encode(sha256(convert_to('round-fixture','UTF8')),'hex'),
                       clock_timestamp()+interval '1 hour')
                """, company, application);
    }
}
