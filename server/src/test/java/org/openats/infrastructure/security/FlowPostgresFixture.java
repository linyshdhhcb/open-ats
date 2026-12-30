package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Shared isolated company, flow configuration and real staff sessions. */
abstract class FlowPostgresFixture extends RecruitingPostgresFixture {
    protected static final String FLOW = "/application/flow/";
    protected static final List<String> CONFIG = List.of("FLOW_READ", "FLOW_EDIT", "FLOW_PUBLISH", "FLOW_RETIRE");
    protected static final List<String> BUSINESS = List.of("OPENING_CREATE", "OPENING_READ", "OPENING_BIND_FLOW",
            "APPLICATION_ELIMINATE", "APPLICATION_WITHDRAW", "APPLICATION_REACTIVATE", "APPLICATION_PAUSE", "APPLICATION_RESUME", "APPLICATION_RETURN_STAGE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "OFFER_ISSUE", "OFFER_RESPOND", "OFFER_RELEASE",
            "OFFER_ARRIVAL", "OFFER_READ", "OFFER_CREATE", "SALARY_WRITE", "RESUME_READ",
            "APPLICATION_REGISTER", "APPLICATION_READ", "APPLICATION_ADVANCE", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");
    protected long company, north, initial, opening;
    protected ObjectNode graph;
    protected volatile boolean dynamicEnabled;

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

    protected JsonNode call(long user, String path, Map<String, ?> body) throws Exception {
        return perform(user, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    protected Map<String, Object> page(long companyId) {
        return new HashMap<>(Map.of("companyId", companyId, "pageNum", 1, "pageSize", 20));
    }

    protected JsonNode detail(long id) throws Exception {
        return success(call(MANAGER, FLOW + "detail", Map.of("companyId", company, "flowRevisionId", id)));
    }

    protected Map<String, Object> draft(String key) {
        return new HashMap<>(Map.of("companyId", company, "name", "Hiring", "definition", graph,
                "sourceRevisionId", initial, "expectedVersion", 0, "requestId", key));
    }

    protected Map<String, Object> decision(long id, long expected, String key) {
        return Map.of("companyId", company, "flowRevisionId", id, "expectedVersion", expected, "requestId", key);
    }

    protected Map<String, Object> bind(long id, long expected, String key) {
        return Map.of("openingId", opening, "flowRevisionId", id, "expectedVersion", expected, "requestId", key);
    }

    protected JsonNode register(String key) throws Exception {
        return call(HR, "/application/register", Map.of("openingId", opening, "requestId", key,
                "name", "Applicant", "email", "fixture@example.invalid", "resumeText", "Resume",
                "sourceCode", "REFERRAL", "intentConfirmed", true, "evidenceRef", "confirmed",
                "appliedDate", "2025-01-01", "precision", "DATE"));
    }

    protected static void rejected(JsonNode response) {
        assertNotEquals(0, response.required("code").asInt());
    }

    protected void publishCustom(boolean interviewRequired) throws Exception {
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

    protected Map<String, Object> command(JsonNode receipt, String key) {
        return new HashMap<>(Map.of("applicationId", receipt.required("applicationId").asLong(),
                "visitId", receipt.required("visitId").asLong(), "flowVersion", receipt.required("flowVersion").asInt(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", key));
    }

    protected Map<String, Object> pauseInput(long actor, JsonNode source, String request) throws Exception {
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
}
