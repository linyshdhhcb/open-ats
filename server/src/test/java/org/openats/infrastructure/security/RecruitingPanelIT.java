package org.openats.infrastructure.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Path;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** Opt-in: build web/tests/build-recruiting-panel.mjs first. No live server or credentials. */
class RecruitingPanelIT extends RecruitingPostgresFixture {
    private Map<String, Object> render(Map<String, ?> sample) throws Exception {
        var script = Path.of("..", "scripts", "verify_assignment_panel.py").toAbsolutePath();
        var process = new ProcessBuilder("python", "-I", "-B", "-X", "utf8", script.toString())
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        Map<String, Object> command;
        try {
            try (var input = process.getOutputStream()) {
                json.writeValue(input, sample);
            }
            assertTrue(process.waitFor(60, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue());
            command = json.readValue(process.getInputStream(), new TypeReference<>() {});
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
        return command;
    }

    private static void assertVisitCommand(JsonNode source, Map<String, ?> command) {
        assertEquals(source.required("applicationId").asLong(), ((Number)command.get("applicationId")).longValue());
        assertEquals(source.required("visitId").asLong(), ((Number)command.get("visitId")).longValue());
        assertEquals(source.required("flowVersion").asInt(), ((Number)command.get("flowVersion")).intValue());
        assertEquals(source.required("version").asLong(), ((Number)command.get("expectedVersion")).longValue());
    }

    private JsonNode writeOpening(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/opening/" + operation).contentType("application/json")
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode application(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/application/" + operation).contentType("application/json")
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode flow(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/application/flow/" + operation).contentType("application/json")
                .content(json.writeValueAsBytes(body)));
    }

    private void bindFlow(long company, long id, JsonNode detail) throws Exception {
        var definition = json.readTree(db.queryForObject("SELECT openats_initial_flow()::text", String.class));
        ((com.fasterxml.jackson.databind.node.ArrayNode) definition.required("reasons")).addObject()
                .put("code", "REVIEW").put("label", "Review").put("needsNote", true);
        ((com.fasterxml.jackson.databind.node.ArrayNode) definition.required("reasons")).addObject()
                .put("code", "UNMATCHED").put("label", "Unmatched").put("needsNote", false);
        var edge = ((com.fasterxml.jackson.databind.node.ArrayNode) definition.required("edges")).addObject();
        edge.put("from", "INTERVIEW").put("to", "SCREENING").put("action", "RETURN")
                .put("permission", "APPLICATION_RETURN_STAGE").put("reasonRequired", true);
        edge.putArray("roles").add("R04");
        edge.putArray("conditions");
        edge.putArray("reasonCodes").add("REVIEW");
        var draft = success(flow(MANAGER, "save", Map.of("companyId", company, "name", "Second",
                "requestId", "panel-flow", "definition", definition, "expectedVersion", 0)));
        long revision = draft.required("flowRevisionId").asLong();
        success(flow(MANAGER, "publish", Map.of("companyId", company, "flowRevisionId", revision,
                "requestId", "panel-publish", "expectedVersion", draft.required("version").asLong())));
        var choices = flow(HR, "queryPage", Map.of("companyId", company, "openingId", id,
                "pageNum", 1, "pageSize", 10, "status", "PUBLISHED"));
        assertEquals(2, success(choices).required("total").asInt());
        var preview = writeOpening(HR, "changePreview", Map.of("openingId", id,
                "expectedVersion", detail.required("version").asLong(), "flowRevisionId", revision));
        assertTrue(success(preview).required("allowed").asBoolean());
        var change = render(Map.of("actor", HR, "target", detail, "operation", "bindFlow",
                "choices", choices, "preview", preview, "flowRevisionId", revision));
        denied(writeOpening(MANAGER, "bindFlow", change));
        var receipt = success(writeOpening(HR, "bindFlow", change));
        assertEquals(receipt, success(writeOpening(HR, "bindFlow", change)));
        assertEquals(2, success(perform(HR, get("/opening/detail/{id}", id))).required("flowVersion").asInt());
    }

    private void returnStage(long id) throws Exception {
        var first = success(application(HR, "register", Map.of("openingId", id, "requestId", "next-intake",
                "name", "Second", "email", "second@example.invalid", "resumeText", "Resume",
                "sourceCode", "REFERRAL", "intentConfirmed", true, "evidenceRef", "confirmed",
                "appliedDate", "2025-01-01", "precision", "DATE")));
        var moved = success(application(HR, "advance", Map.of("applicationId", first.get("applicationId"),
                "expectedVersion", 1, "visitId", first.get("visitId"), "flowVersion", 2,
                "targetStage", "INTERVIEW", "requestId", "enter-interview")));
        var card = success(application(HR, "queryPage", Map.of("openingId", id, "flowVersion", 2,
                "stage", "INTERVIEW", "pageNum", 1, "pageSize", 8))).required("list").required(0);
        var preview = application(HR, "actionPreview", Map.of("action", "RETURN", "applicationId", first.get("applicationId"),
                "expectedVersion", 2, "visitId", moved.get("visitId"), "flowVersion", 2));
        assertTrue(success(preview).required("allowed").asBoolean());
        var job = success(perform(HR, get("/opening/detail/{id}", id)));
        var command = render(Map.of("operation", "returnStage", "actor", HR, "company", context(HR).required(0),
                "card", card, "target", job, "preview", preview, "permissions", List.of("application:board", "application:returnStage")));
        assertVisitCommand(card, command);
        denied(application(MANAGER, "returnStage", command));
        var result = success(application(HR, "returnStage", command));
        assertEquals("SCREENING", result.required("stage").asText());
        assertNotEquals(first.required("visitId"), result.required("visitId"));
        assertEquals(result, success(application(HR, "returnStage", command)));
        terminalAction(job, id, "SCREENING", "eliminate", "ELIMINATED");
        terminalAction(job, id, "ELIMINATED", "reactivate", "SCREENING");
        for (var op : List.of("pause", "resume", "pause")) {
            terminalAction(job, id, "SCREENING", op, "SCREENING");
        }
        terminalAction(job, id, "SCREENING", "withdraw", "WITHDRAWN");
        assertEquals(1, count("SELECT count(*) FROM t_stage_pause WHERE end_kind='RESUME' AND ended_at IS NOT NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_pause WHERE end_kind='WITHDRAW' AND ended_at IS NOT NULL"));
        assertEquals(1, count("SELECT count(DISTINCT visit_id) FROM t_stage_pause"));
        assertEquals(2, count("SELECT count(*) FROM t_advance_receipt WHERE command IN ('REACTIVATE','WITHDRAW') "
                + "AND evidence_ref='fixture-approval' AND verified_at<=completed_at"));
    }

    private void terminalAction(JsonNode job, long id, String stage, String operation, String expected) throws Exception {
        var row = success(application(HR, "queryPage", Map.of("openingId", id, "flowVersion", 2, "stage", stage,
                "pageNum", 1, "pageSize", 8))).required("list").required(0);
        var action = operation.toUpperCase(java.util.Locale.ROOT);
        var preview = application(HR, "actionPreview", Map.of("action", action,
                "applicationId", row.required("applicationId"), "expectedVersion", row.required("version"),
                "visitId", row.required("reactivate".equals(operation) ? "terminalVisitId" : "visitId"), "flowVersion", 2));
        assertTrue(success(preview).required("allowed").asBoolean(), preview::toString);
        var command = render(Map.of("operation", operation, "actor", HR, "company", context(HR).required(0),
                "card", row, "target", job, "action", action, "preview", preview,
                "permissions", List.of("application:board", "application:" + operation)));
        denied(application(MANAGER, operation, command));
        var changed = success(application(HR, operation, command));
        assertEquals(expected, changed.required("stage").asText());
        assertEquals(changed, success(application(HR, operation, command)));
    }

    private void schedule(long company, long id, JsonNode advanced) throws Exception {
        var jobs = writeOpening(HR, "queryPage", Map.of("companyId", company, "pageNum", 1, "pageSize", 10));
        var cards = application(HR, "queryPage", Map.of("openingId", id, "pageNum", 1, "pageSize", 10,
                "capability", "SCHEDULE"));
        var choices = perform(HR, get("/recruiting/choices").param("purpose", "schedule")
                .param("companyId", Long.toString(company)).param("departmentId", Long.toString(WEST)));
        success(jobs);
        success(cards);
        success(choices);
        var command = render(Map.of("actor", HR, "operation", "schedule", "jobs", jobs, "cards", cards,
                "company", context(HR).required(0), "roles", Map.of("schedule", choices)));
        assertVisitCommand(advanced, command);
        var data = json.writeValueAsBytes(command);
        denied(perform(MANAGER, post("/interview/schedule").contentType("application/json").content(data)));
        var receipt = success(perform(HR, post("/interview/schedule").contentType("application/json").content(data)));
        assertEquals(receipt, success(perform(HR, post("/interview/schedule").contentType("application/json").content(data))));
        assertEquals(1, count("SELECT count(*) FROM t_interview i JOIN t_stage_visit v USING(visit_id) WHERE v.flow_version=1"));
    }

    private void closure(long company) throws Exception {
        long id = success(writeOpening(HR, "create", Map.of("requestId", "panel-close", "companyId", company,
                "departmentId", WEST, "title", "Auditor", "location", "Fixture", "ownerEmployeeId", HR,
                "seatCount", 1))).required("openingId").asLong();
        for (var op : List.of("close", "reopen")) {
            var target = success(perform(HR, get("/opening/detail/{id}", id)));
            var sample = new java.util.HashMap<String, Object>(Map.of("operation", op, "actor", HR, "target", target,
                    "company", context(HR).required(0), "permissions", List.of("opening:query", "opening:" + op)));
            if ("close".equals(op)) {
                var preview = writeOpening(HR, "closePreview", Map.of("openingId", id,
                        "periodId", target.required("periodId"), "expectedVersion", target.required("version")));
                assertTrue(success(preview).required("items").isEmpty());
                sample.put("preview", preview);
            }
            var command = render(sample);
            denied(writeOpening(MANAGER, op, command));
            var receipt = success(writeOpening(HR, op, command));
            assertEquals(receipt, success(writeOpening(HR, op, command)));
            var after = success(perform(HR, get("/opening/detail/{id}", id)));
            assertEquals("close".equals(op) ? "CLOSED" : "ACCEPTING", after.required("intakeStatus").asText());
        }
        assertEquals(2, count("SELECT count(*) FROM t_opening_period WHERE opening_id=" + id));
    }

    private void transfer(long id, long company) throws Exception {
        long targetId = success(writeOpening(HR, "create", Map.of("requestId", "panel-target", "companyId", company,
                "departmentId", WEST, "title", "Planner", "location", "Fixture", "ownerEmployeeId", HR,
                "seatCount", 1))).required("openingId").asLong();
        var card = success(application(HR, "queryPage", Map.of("openingId", id, "flowVersion", 1,
                "stage", "INTERVIEW", "pageNum", 1, "pageSize", 8))).required("list").required(0);
        var choices = application(HR, "caseTargets", Map.of("sourceApplicationId", card.required("applicationId"),
                "sourceVersion", card.required("version"), "pageNum", 1, "pageSize", 10));
        assertEquals(1, success(choices).required("total").asInt());
        var permissions = List.of("application:board", "application:query", "application:caseRead",
                "application:caseCreate", "application:caseDecision", "application:register",
                "application:correct", "application:metricAdjust");
        var command = render(Map.of("operation", "caseCreate", "company", context(HR).required(0), "actor", HR,
                "target", success(perform(HR, get("/opening/detail/{id}", id))), "card", card,
                "permissions", permissions, "choices", choices));
        denied(application(MANAGER, "caseCreate", command));
        var created = success(application(HR, "caseCreate", command));
        assertEquals(created, success(application(HR, "caseCreate", command)));
        var detail = success(application(HR, "caseDetail", Map.of("caseId", created.required("caseId"),
                "openingId", targetId, "side", "TARGET")));
        var decision = render(Map.of("operation", "caseDecision", "company", context(HR).required(0), "actor", HR,
                "target", success(perform(HR, get("/opening/detail/{id}", targetId))), "detail", detail,
                "permissions", permissions, "side", "TARGET"));
        denied(application(MANAGER, "caseDecision", decision));
        var result = success(application(HR, "caseDecision", decision));
        assertEquals("REJECTED", result.required("status").asText());
        assertEquals(result, success(application(HR, "caseDecision", decision)));
        assertEquals(2, count("SELECT count(*) FROM t_application_case_event"));
        var correction = render(Map.of("operation", "caseCreate", "caseType", "CORRECTION",
                "company", context(HR).required(0), "actor", HR,
                "target", success(perform(HR, get("/opening/detail/{id}", id))), "card", card,
                "permissions", permissions, "choices", choices));
        assertEquals("CORRECTION", correction.get("caseType"));
        denied(application(MANAGER, "caseCreate", correction));
        var proposed = success(application(HR, "caseCreate", correction));
        assertEquals(proposed, success(application(HR, "caseCreate", correction)));
        assertEquals(1, count("SELECT count(*) FROM t_application_case WHERE case_type='CORRECTION' AND status='PENDING'"));
        assertEquals(0, count("SELECT count(*) FROM t_application WHERE opening_id=" + targetId));
    }

    @Test
    void intakeRoundTrip() throws Exception {
        var actions = List.of("OPENING_READ", "OPENING_CREATE", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE",
                "APPLICATION_CORRECT", "APPLICATION_METRIC_ADJUST",
                "APPLICATION_CASE_READ", "APPLICATION_CASE_CREATE", "APPLICATION_CASE_DECISION",
                "OPENING_CLOSE", "OPENING_REOPEN", "OPENING_FREEZE_SEAT", "OPENING_UNFREEZE_SEAT", "OPENING_REVISE_JD", "OPENING_BIND_FLOW", "APPLICATION_REGISTER", "APPLICATION_READ",
                "APPLICATION_ADVANCE", "APPLICATION_RETURN_STAGE", "INTERVIEW_SCHEDULE",
                "APPLICATION_ELIMINATE", "APPLICATION_REACTIVATE", "APPLICATION_WITHDRAW", "APPLICATION_PAUSE", "APPLICATION_RESUME");
        var approval = bean(RecruitingApprovalProperties.class).getApprovals().stream()
                .filter(a -> "main".equals(a.getApprovalRef())).findFirst().orElseThrow();
        var allowed = new java.util.ArrayList<>(actions);
        allowed.add("INTERVIEW_RESULT");
        approval.setActions(allowed);
        approval.setInterviewerEmployeeIds(List.of(BACKUP));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,351),(43001,352),(43001,353)");
        approval.setConfigActions(List.of("FLOW_READ", "FLOW_EDIT", "FLOW_PUBLISH"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,331),(43001,332),(43001,341),(43001,342),(43001,381),(43001,382),(43001,383),(43001,384),(43001,385),(43001,386),(43001,387),(43001,388),(43001,390),(43001,391),(43001,392),(43001,393),(43001,394),(43001,389),(43001,395)");
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,369),(43001,376),(43001,377),(43001,378),(43001,380)");
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,321),(43001,322),(43001,371),(43001,372),(43001,375)");
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES(43001,41003)");
        long company = initialize().required("companyId").asLong();
        var grant = grant(company, "intake-owner");
        grant.put("actions", actions);
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var reviewer = grant(company, "panel-interviewer");
        reviewer.put("roleCode", "R09");
        reviewer.put("employeeId", BACKUP);
        reviewer.put("fields", List.of());
        reviewer.put("actions", List.of("INTERVIEW_RESULT"));
        success(send(MANAGER, "grant", reviewer));
        try {
            long id = success(writeOpening(HR, "create", Map.of("requestId", "panel-create", "companyId", company,
                    "departmentId", WEST, "title", "Analyst", "location", "Fixture", "ownerEmployeeId", HR,
                    "seatCount", 1))).required("openingId").asLong();
            var target = success(perform(HR, get("/opening/detail/{id}", id)));
            for (var op : List.of("stopIntake", "resumeIntake")) {
                var change = render(Map.of("actor", HR, "company", context(HR).required(0), "target", target, "operation", op));
                denied(writeOpening(MANAGER, op, change));
                var receipt = success(writeOpening(HR, op, change));
                assertEquals(receipt, success(writeOpening(HR, op, change)));
                target = success(perform(HR, get("/opening/detail/{id}", id)));
                assertEquals(op.equals("stopIntake") ? "STOPPED" : "ACCEPTING", target.required("intakeStatus").asText());
            }
            assertEquals(1, count("SELECT count(*) FROM t_opening_period"));
            assertEquals(3, count("SELECT count(*) FROM t_opening_receipt"));
            var jd = render(Map.of("target", target, "operation", "reviseJD"));
            denied(writeOpening(MANAGER, "reviseJD", jd));
            var published = success(writeOpening(HR, "reviseJD", jd));
            assertEquals(published, success(writeOpening(HR, "reviseJD", jd)));
            var detail = success(perform(HR, get("/opening/detail/{id}", id)));
            assertEquals(1, detail.required("jdRevisionNo").asInt());
            assertEquals(1, detail.required("jdHistory").size());
            assertEquals(jd.get("responsibilities"), detail.required("jdHistory").required(0)
                    .required("responsibilities").asText());
            var registered = success(application(HR, "register", Map.of("openingId", id, "requestId", "panel-intake",
                    "name", "Applicant", "email", "fixture@example.invalid", "resumeText", "Resume",
                    "sourceCode", "REFERRAL", "intentConfirmed", true, "evidenceRef", "confirmed",
                    "appliedDate", "2025-01-01", "precision", "DATE")));
            bindFlow(company, id, detail);
            var page = success(application(HR, "queryPage", Map.of("openingId", id, "flowVersion", 1,
                    "stage", "SCREENING", "pageNum", 1, "pageSize", 8)));
            var card = page.required("list").required(0);
            assertEquals(registered.required("applicationId"), card.required("applicationId"));
            var command = render(Map.of("actor", HR, "target", detail, "card", card, "operation", "advance",
                    "company", context(HR).required(0)));
            assertVisitCommand(card, command);
            denied(application(MANAGER, "advance", command));
            var advanced = success(application(HR, "advance", command));
            assertEquals("INTERVIEW", advanced.required("stage").asText());
            assertEquals(advanced, success(application(HR, "advance", command)));
            assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE flow_version=1 AND exited_at IS NULL"));
            schedule(company, id, advanced);
            returnStage(id);
            for (var op : List.of("freezeSeat", "unfreezeSeat")) {
                var current = success(perform(HR, get("/opening/detail/{id}", id)));
                var seat = current.required("seats").required(0);
                var change = render(Map.of("target", current, "operation", op, "actor", HR,
                        "company", context(HR).required(0), "seatId", seat.required("seatId"),
                        "permissions", List.of("opening:query", "opening:" + op)));
                denied(writeOpening(MANAGER, op, change));
                var receipt = success(writeOpening(HR, op, change));
                assertEquals(receipt, success(writeOpening(HR, op, change)));
                assertEquals(op.equals("freezeSeat") ? 1 : 0,
                        count("SELECT count(*) FROM t_opening_seat_freeze WHERE ended_at IS NULL"));
            }
            assertEquals(1, count("SELECT count(*) FROM t_opening_seat_freeze WHERE ended_at IS NOT NULL"));
            transfer(id, company);
            closure(company);
        } finally {
            db.batchUpdate("DELETE FROM t_opening_disposition", "DELETE FROM t_application_case_event", "DELETE FROM t_application_case",
                    "DELETE FROM t_interview_receipt", "DELETE FROM t_interview_participation",
                    "DELETE FROM t_interview", "DELETE FROM t_advance_receipt", "DELETE FROM t_application_receipt",
                    "DELETE FROM t_stage_pause", "DELETE FROM t_stage_visit", "DELETE FROM t_application", "DELETE FROM t_resume", "DELETE FROM t_candidate",
                    "UPDATE t_opening SET jd_revision_no=NULL", "DELETE FROM t_opening_jd_revision",
                    "DELETE FROM t_opening_receipt", "DELETE FROM t_opening_seat_freeze", "DELETE FROM t_opening_seat",
                    "DELETE FROM t_opening_period", "DELETE FROM t_opening");
        }
    }

    @Test
    void renderedGrantRoundTrip() throws Exception {
        var policy = bean(RecruitingApprovalProperties.class).getApprovals().stream()
                .filter(a -> "main".equals(a.getApprovalRef())).findFirst().orElseThrow();
        policy.setActions(List.of("OPENING_READ", "APPLICATION_PAUSE", "INTERVIEW_RESULT"));
        policy.setInterviewerEmployeeIds(List.of(HR));
        long company = initialize().required("companyId").asLong();
        var roles = json.createObjectNode();
        for (String role : List.of("R04", "R09")) {
            var response = perform(MANAGER, get("/recruiting/choices").param("purpose", role)
                    .param("companyId", Long.toString(company)));
            success(response);
            roles.set(role, response);
        }
        var command = render(Map.of("actor", MANAGER, "company", context(MANAGER).required(0), "roles", roles));
        assertEquals(List.of("APPLICATION_PAUSE"), command.get("actions"));
        var receipt = success(send(MANAGER, "grant", command));
        assertEquals(receipt, success(send(MANAGER, "grant", command)));
        var grants = context(HR).required(0).required("assignments");
        assertEquals(1, grants.size());
        assertEquals("APPLICATION_PAUSE", grants.required(0).required("actions").required(0).asText());
        assertEquals(WEST, grants.required(0).required("departmentId").asLong());
        denied(send(HR, "grant", command));
    }
}
