package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import static org.junit.jupiter.api.Assertions.*;

/** Preview, single-owner authorization, atomic migration, compensation and lock contention. */
class FlowMigrationPostgresTest extends FlowPostgresFixture {
    @AfterEach
    void clearMigrationItems() {
        db.update("DELETE FROM t_flow_migration_item");
    }

    private static final String MIGRATION = "/application/migration/";

    private void permitMigration() {
        var companyPolicy = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        var actions = new java.util.ArrayList<>(companyPolicy.getActions());
        actions.addAll(List.of("APPLICATION_MIGRATE", "APPLICATION_MIGRATE_REVERT"));
        companyPolicy.setActions(actions);
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,404),(43001,405),(43001,406)");
        db.update("""
                UPDATE t_recruiting_assignment SET actions=actions||',APPLICATION_MIGRATE,APPLICATION_MIGRATE_REVERT'
                WHERE assignment_id=(SELECT owner_assignment_id FROM t_opening WHERE opening_id=?)
                """,opening);
    }

    private Map<String,Object> migrationCommand(String request, boolean revert, long... ids) throws Exception {
        return migrationFor(HR,request,revert,ids);
    }

    private Map<String,Object> migrationFor(long actor, String request, boolean revert, long... ids) throws Exception {
        var q = new HashMap<String,Object>();
        q.put("openingId", opening);
        q.put("ids", ids);
        var preview = success(call(actor, MIGRATION + (revert ? "revertPreview" : "preview"), q));
        assertTrue(preview.required("allowed").asBoolean(), preview.toString());
        q.remove("ids");
        q.put("mappings",preview.required("rows"));
        q.put("previewDigest", preview.required("digest"));
        q.put("requestId", request);
        q.put("reason", "已核实业务阶段等价");
        return q;
    }

    @Test
    void migrationPreservesFilteredCalendarsAndCompletedWork() throws Exception {
        var manager = grant(company,"team");
        manager.putAll(Map.of("roleCode","R03","employeeId",BACKUP,"actions",List.of("OPENING_READ"),"fields",List.of()));
        success(send(MANAGER,"grant",manager));
        var interviewer = grant(company,"interviewer");
        interviewer.putAll(Map.of("roleCode","R09","employeeId",OTHER,"actions",List.of("INTERVIEW_RESULT"),"fields",List.of()));
        success(send(MANAGER,"grant",interviewer));
        var scheduled = success(register("scheduled"));
        var advance = command(scheduled,"move");
        advance.put("targetStage","INTERVIEW");
        var plan = command(success(call(HR,"/application/advance",advance)),"schedule");
        plan.putAll(Map.of("interviewerEmployeeId",OTHER,"startLocal","2025-01-02T10:00:00",
                "endLocal","2025-01-02T11:00:00","zoneId","Asia/Shanghai","location","West"));
        success(call(HR,"/interview/schedule",plan));
        var original = success(register("pending"));
        long id = original.required("applicationId").asLong();
        long visit = original.required("visitId").asLong();
        db.update("""
            INSERT INTO t_work_deadline(company_id,item_key,application_id,visit_id,due_at,calendar_version,updated_by)
            VALUES(?,?,?,?,'2025-01-03 09:00+08',1,?)
            """,company,"SCREENING-"+visit,id,visit,BACKUP);
        publishCustom(false);
        permitMigration();
        var meeting = Map.<String,Object>of("from","2025-01-02T02:00:00Z","to","2025-01-02T03:00:00Z",
                "keyword","Analyst","kind","INTERVIEW","status","PENDING");
        var screening = Map.<String,Object>of("kind","SCREENING","ownerId",HR,"keyword","Analyst",
                "status","OVERDUE","from","2025-01-03T01:00:00Z","to","2025-01-03T02:00:00Z");
        var completed = Map.<String,Object>of("kind","SCREENING","ownerId",HR,"status","DONE");
        var history = migrationWork(HR,completed);
        assertEquals(1,history.required("total").asInt());
        var originalTask = migrationWork(HR,screening).required("list").required(0);
        var interview = migrationWork(OTHER,meeting);
        assertEquals(1,interview.required("calendar").size());
        var formerKeys = new java.util.ArrayList<String>();
        for (int iteration=0;iteration<3;iteration++) {
            if (iteration>0) {
                boolean revert = iteration==2;
                var command = migrationCommand("batch-"+iteration,revert,id);
                visit = success(call(HR,MIGRATION+(revert ? "revert" : "execute"),command))
                        .required(0).required("targetVisitId").asLong();
            }
            assertEquals(history,migrationWork(HR,completed));
            assertEquals(interview,migrationWork(OTHER,meeting));
            assertEquals(0,migrationWork(OTHER,screening).required("total").asInt());
            assertEquals(0,migrationWork(MANAGER,screening).required("total").asInt());
            for (long actor : List.of(HR,BACKUP)) {
                var inbox = migrationWork(actor,screening);
                assertEquals(1,inbox.required("total").asInt());
                assertEquals(1,inbox.required("counts").required("overdue").asInt());
                assertEquals(inbox.required("list"),inbox.required("calendar"));
                var task = inbox.required("list").required(0);
                assertEquals("SCREENING-"+visit,task.required("itemKey").asText());
                assertEquals(originalTask.required("dueAt"),task.required("dueAt"));
                assertEquals(originalTask.required("openedAt"),task.required("openedAt"));
                assertEquals(actor==HR,task.hasNonNull("applicationId"));
                for (String stale : formerKeys)
                    assertEquals(0,migrationWork(actor,Map.of("itemKey",stale)).required("total").asInt());
                var interviews = new HashMap<>(meeting);
                interviews.put("ownerId",HR);
                var appointment = migrationWork(actor,interviews);
                assertEquals(1,appointment.required("total").asInt());
                assertEquals(appointment.required("list"),appointment.required("calendar"));
            }
            formerKeys.add("SCREENING-"+visit);
        }
        assertEquals(1,count("SELECT count(*) FROM t_interview"));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_item"));
    }

    private JsonNode migrationWork(long actor, Map<String,?> filters) throws Exception {
        var query = new HashMap<String,Object>(filters);
        query.putAll(Map.of("scope",actor==BACKUP ? "TEAM" : "MINE","companyId",company,"pageNum",1,"pageSize",1));
        return success(call(actor,"/workbench/queryPage",query));
    }

    @Test
    void migrationEligibilityFollowsTheSingleOwnerGrant() throws Exception {
        long id = success(register("eligibility")).required("applicationId").asLong();
        publishCustom(false);
        permitMigration();
        var query = Map.of("openingId",opening,"ids",List.of(id));
        var move = migrationCommand("move",false,id);
        assertTrue(ownerActions().contains("APPLICATION_MIGRATE"));
        var extra = grant(company,"separate");
        extra.put("actions",List.of("OPENING_READ","APPLICATION_ADVANCE","APPLICATION_MIGRATE","APPLICATION_MIGRATE_REVERT"));
        extra.put("fields",List.of());
        success(send(MANAGER,"grant",extra));
        long owner = db.queryForObject("SELECT owner_assignment_id FROM t_opening",Long.class);
        String actions = db.queryForObject("SELECT actions FROM t_recruiting_assignment WHERE assignment_id=?",String.class,owner);
        for (String removed : List.of("APPLICATION_ADVANCE","APPLICATION_READ","APPLICATION_MIGRATE")) {
            String restricted = java.util.Arrays.stream(actions.split(",")).filter(a -> !a.equals(removed))
                    .collect(java.util.stream.Collectors.joining(","));
            db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",restricted,owner);
            assertFalse(ownerActions().contains("APPLICATION_MIGRATE"));
            denied(call(HR,MIGRATION+"preview",query));
            denied(call(HR,MIGRATION+"execute",move));
        }
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",actions,owner);
        db.update("UPDATE t_opening SET confidential=true WHERE opening_id=?",opening);
        denied(perform(HR,org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/opening/detail/{id}",opening)));
        denied(call(HR,MIGRATION+"preview",query));
        denied(call(HR,MIGRATION+"execute",move));
        db.update("UPDATE t_opening SET confidential=false WHERE opening_id=?",opening);
        assertEquals(0,count("SELECT count(*) FROM t_flow_migration_item"));
        assertEquals(1,count("SELECT count(*) FROM t_stage_visit"));
        success(call(HR,MIGRATION+"execute",move));
        var revert = migrationCommand("revert",true,id);
        db.update("UPDATE t_recruiting_assignment SET actions=replace(actions,',APPLICATION_MIGRATE_REVERT','') WHERE assignment_id=?",owner);
        assertFalse(ownerActions().contains("APPLICATION_MIGRATE_REVERT"));
        denied(call(HR,MIGRATION+"revertPreview",query));
        denied(call(HR,MIGRATION+"revert",revert));
        assertEquals(1,count("SELECT count(*) FROM t_flow_migration_item"));
    }

    private List<String> ownerActions() throws Exception {
        var response = perform(HR,org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/opening/detail/{id}",opening));
        return json.convertValue(success(response).required("allowedActions"),new com.fasterxml.jackson.core.type.TypeReference<>() {});
    }

    @Test
    void migrationCompetingRequestsAndRevokedReplay() throws Exception {
        var a = success(register("contest"));
        long id = a.required("applicationId").asLong();
        publishCustom(false);
        permitMigration();
        var left = migrationCommand("left",false,id);
        var right = migrationCommand("right",false,id);
        var race = heldUntilBlocked(() -> call(HR,MIGRATION+"execute",left),
                () -> call(HR,MIGRATION+"execute",right));
        var receipt = success(race.get(0));
        rejectedWithoutData(race.get(1));
        assertEquals(receipt,success(call(HR,MIGRATION+"execute",left)));
        var different = new HashMap<>(left);
        var mappings = ((JsonNode)left.get("mappings")).deepCopy();
        ((ObjectNode)mappings.required(0)).put("targetFlow",3);
        different.put("mappings",mappings);
        rejectedWithoutData(call(HR,MIGRATION+"execute",different));
        long owner = db.queryForObject("SELECT owner_assignment_id FROM t_opening",Long.class);
        var revoked = heldUntilBlocked(() -> send(MANAGER,"revoke",Map.of("companyId",company,
                "assignmentId",owner,"expectedVersion",1,"reason","End responsibility","requestId","lost")),
                () -> call(HR,MIGRATION+"execute",left));
        denied(revoked.get(1));
        rejectedWithoutData(call(HR,MIGRATION+"execute",left));
        assertEquals(1,count("SELECT count(*) FROM t_flow_migration_item"));
        assertEquals(1,count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND flow_version=2"));
        assertEquals(1,count("SELECT count(*) FROM t_stage_visit WHERE exit_action='MIGRATE'"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE version=2"));
    }

    @Test
    void migrationTwoOwnersContendForOneVisit() throws Exception {
        long id = success(register("handover")).required("applicationId").asLong();
        publishCustom(false);
        permitMigration();
        var former = migrationCommand("former",false,id);
        var handoff = migrationHandoff();
        success(call(BACKUP,"/opening/reassign",handoff));
        var current = migrationFor(OTHER,"current",false,id);
        assertEquals(former.get("mappings"),current.get("mappings"));
        var race = heldUntilBlocked(() -> call(OTHER,MIGRATION+"execute",current),
                () -> call(HR,MIGRATION+"execute",former));
        denied(race.get(1));
        rejectedWithoutData(call(HR,MIGRATION+"execute",former));
        assertEquals(success(race.get(0)),success(call(OTHER,MIGRATION+"execute",current)));
        assertEquals(OTHER,db.queryForObject("SELECT actor_id FROM t_flow_migration_item",Long.class));
        assertEquals(1,count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL"));
        assertEquals(2,count("SELECT count(*) FROM t_stage_visit"));
    }

    private Map<String,Object> migrationHandoff() throws Exception {
        var lead = grant(company,"lead");
        lead.putAll(Map.of("roleCode","R03","employeeId",BACKUP,"actions",List.of("OPENING_READ","OPENING_REASSIGN"),
                "fields",List.of()));
        success(send(MANAGER,"grant",lead));
        var next = grant(company,"next");
        var rights = new java.util.ArrayList<>(BUSINESS);
        rights.add("APPLICATION_MIGRATE");
        next.putAll(Map.of("employeeId",OTHER,"actions",rights,"fields",List.of()));
        success(send(MANAGER,"grant",next));
        return Map.of("openingId",opening,"expectedVersion",db.queryForObject("SELECT version FROM t_opening",Long.class),
                "previousAssignmentId",db.queryForObject("SELECT owner_assignment_id FROM t_opening",Long.class),
                "requestId","reassign","ownerEmployeeId",OTHER,"reason","Handoff");
    }

    private void rejectedWithoutData(JsonNode result) {
        rejected(result);
        assertFalse(result.hasNonNull("data"));
        assertFalse(result.toString().contains("fixture@example.invalid"));
    }

    /** Run the first request in a real outer transaction. Commit only after PostgreSQL
     * confirms the other MVC worker is on an independent connection waiting for us. */
    private List<JsonNode> heldUntilBlocked(Callable<JsonNode> winner, Callable<JsonNode> challenger) throws Exception {
        var manager = bean(DataSourceTransactionManager.class);
        var jdbc = new JdbcTemplate(java.util.Objects.requireNonNull(manager.getDataSource()));
        var worker = Executors.newSingleThreadExecutor();
        var tx = manager.getTransaction(new DefaultTransactionDefinition());
        try {
            Integer holder = jdbc.queryForObject("SELECT pg_backend_pid()",Integer.class);
            var first = winner.call();
            success(first);
            long start = System.nanoTime();
            var waiter = worker.submit(challenger);
            List<Integer> waiting;
            do {
                waiting = jdbc.queryForList("""
                        SELECT DISTINCT pid FROM pg_locks WHERE NOT granted AND ?=ANY(pg_blocking_pids(pid))
                        """,Integer.class,holder);
                if (!waiting.isEmpty()) break;
                assertFalse(waiter.isDone(),"Competing command completed before the first transaction committed");
                Thread.sleep(10);
            } while (System.nanoTime()-start < TimeUnit.SECONDS.toNanos(30));
            assertEquals(1,waiting.size(),"The second connection never waited on the first");
            assertNotEquals(holder,waiting.get(0));
            assertFalse(waiter.isDone());
            manager.commit(tx);
            var second = waiter.get(30,TimeUnit.SECONDS);
            assertEquals(0,db.queryForObject("SELECT cardinality(pg_blocking_pids(?))",Integer.class,waiting.get(0)));
            System.out.printf("Migration lock observed, elapsed to completion %d ms, business codes %d / %d%n",
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start),first.path("code").asInt(),second.path("code").asInt());
            return List.of(first,second);
        } finally {
            if (!tx.isCompleted()) manager.rollback(tx);
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(30,TimeUnit.SECONDS));
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"advance","schedule","draft","handoff"})
    void migrationLosesWhenTheSecondApplicationChanges(String action) throws Exception {
        raceMigrationAgainst(action,false);
    }

    @ParameterizedTest
    @ValueSource(strings={"advance","schedule","draft","handoff"})
    void migrationWinsBeforeTheOldVisitCommand(String action) throws Exception {
        raceMigrationAgainst(action,true);
    }

    private void raceMigrationAgainst(String action, boolean migrationFirst) throws Exception {
        var untouched = success(register("first"));
        var subject = success(register("second"));
        boolean meetingStage = "schedule".equals(action) || "draft".equals(action);
        if (meetingStage) {
            var advance = command(subject,"advance-first");
            advance.put("targetStage","INTERVIEW");
            subject = success(call(HR,"/application/advance",advance));
        }
        publishCustom(false);
        permitMigration();
        var batch = migrationCommand("batch",false,untouched.required("applicationId").asLong(),
                subject.required("applicationId").asLong());
        var body = command(subject,"competing-action");
        String endpoint;
        switch (action) {
            case "schedule" -> {
                var interviewer = grant(company,"interviewer");
                interviewer.putAll(Map.of("roleCode","R09","employeeId",OTHER,"actions",List.of("INTERVIEW_RESULT"),"fields",List.of()));
                success(send(MANAGER,"grant",interviewer));
                body.putAll(Map.of("interviewerEmployeeId",OTHER,"startLocal","2025-01-01T10:00:00",
                        "endLocal","2025-01-01T11:00:00","zoneId","Asia/Shanghai","location","West"));
                endpoint = "/interview/schedule";
            }
            case "draft" -> {
                body.putAll(Map.of("amount","1000.00","currency","EUR","period","YEAR",
                        "seatId",db.queryForObject("SELECT seat_id FROM t_opening_seat",Long.class)));
                endpoint = "/offer/create";
            }
            case "handoff" -> {
                body.clear();
                body.putAll(migrationHandoff());
                endpoint = "/opening/reassign";
            }
            default -> {
                body.put("targetStage","INTERVIEW");
                endpoint = "/application/advance";
            }
        }
        boolean handoff = "handoff".equals(action);
        Callable<JsonNode> competing = () -> call(handoff ? BACKUP : HR,endpoint,body);
        Callable<JsonNode> migration = () -> call(HR,MIGRATION+"execute",batch);
        var race = migrationFirst ? heldUntilBlocked(migration,competing) : heldUntilBlocked(competing,migration);
        if (migrationFirst && handoff) {
            // Reassignment compares the opening's own version. The old application visit still cannot be used.
            success(race.get(1));
            var stale = command(subject,"stale");
            stale.put("targetStage","INTERVIEW");
            rejectedWithoutData(call(OTHER,"/application/advance",stale));
            denied(migration.call());
        } else {
            rejectedWithoutData(race.get(1));
            rejectedWithoutData((migrationFirst ? competing : migration).call());
        }
        assertEquals(migrationFirst ? 2 : 0,count("SELECT count(*) FROM t_flow_migration_item"));
        assertEquals(migrationFirst ? 2 : 0,count("SELECT count(*) FROM t_application WHERE flow_version=2"));
        assertEquals(2,count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL"));
        assertEquals(!migrationFirst && action.equals("schedule") ? 1 : 0,count("SELECT count(*) FROM t_interview"));
        assertEquals(!migrationFirst && action.equals("draft") ? 1 : 0,count("SELECT count(*) FROM t_offer"));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_item"));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
        assertEquals(handoff ? OTHER : HR,db.queryForObject("SELECT owner_employee_id FROM t_opening",Long.class));
        assertEquals(migrationFirst ? 2L : 1L,db.queryForObject("SELECT version FROM t_application WHERE application_id=?",
                Long.class,untouched.required("applicationId").asLong()));
    }

    @Test
    void migrateAndCompensate() throws Exception {
        var a = success(register("original"));
        long id = a.required("applicationId").asLong();
        long visit = a.required("visitId").asLong();
        publishCustom(false);
        var q = Map.of("openingId", opening, "ids", List.of(id));
        rejected(call(HR,MIGRATION+"preview",q));
        permitMigration();
        rejected(call(MANAGER,MIGRATION+"preview",q));
        rejected(call(OTHER,MIGRATION+"preview",q));
        db.update("""
            INSERT INTO t_work_deadline(company_id,item_key,application_id,visit_id,due_at,calendar_version,updated_by)
            VALUES(?,?,?,?,'2030-01-01 09:00+08',1,?)
            """,company,"SCREENING-"+visit,id,visit,MANAGER);
        var labels = success(call(HR,MIGRATION+"preview",q)).required("stageLabels");
        assertEquals(graph.required("nodes").required(0).required("label").asText(),labels.required("2").required("CHECK").asText());
        assertFalse(labels.required("2").has("MEET"), "only project stages visible in this preview");
        var move = migrationCommand("move",false,id);
        var fake = new HashMap<>(move);
        var invented = ((JsonNode)move.get("mappings")).deepCopy();
        ((ObjectNode)invented.required(0)).put("targetStage","MEET");
        fake.put("mappings",invented);
        rejected(call(HR,MIGRATION+"execute",fake));
        rejected(call(HR,MIGRATION+"preview",Map.of("openingId",opening,"ids",List.of(id,id))));
        assertEquals(0,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
        assertEquals(1,success(register("original")).required("flowVersion").asInt());
        assertEquals(2,success(register("new")).required("flowVersion").asInt());
        var done = success(call(HR,MIGRATION+"execute",move));
        assertEquals(done,success(call(HR,MIGRATION+"execute",move)));
        assertEquals(1,success(register("original")).required("flowVersion").asInt());
        long next = done.required(0).required("targetVisitId").asLong();
        assertNotEquals(visit,next);
        assertEquals("CHECK", db.queryForObject("SELECT stage FROM t_application WHERE application_id=?",String.class,id));
        assertEquals(1,db.queryForObject("""
            SELECT count(*) FROM t_stage_visit s JOIN t_stage_visit d ON s.exited_at=d.entered_at
            WHERE s.visit_id=? AND d.visit_id=? AND s.flow_version=1 AND d.flow_version=2
                AND s.exit_action='MIGRATE' AND d.exited_at IS NULL
            """, Integer.class,visit,next));
        assertEquals(next,db.queryForObject("""
            SELECT visit_id FROM t_work_deadline WHERE item_key=? AND due_at='2030-01-01 09:00+08'
            """,Long.class,"SCREENING-"+next));
        var stale = command(a,"stale");
        stale.put("targetStage","INTERVIEW");
        rejected(call(HR,"/application/advance",stale));
        var altered = new HashMap<>(move);
        altered.put("reason","changed");
        rejected(call(HR,MIGRATION+"execute",altered));
        var undo = migrationCommand("undo",true,id);
        var compensated = success(call(HR,MIGRATION+"revert",undo));
        assertEquals(compensated,success(call(HR,MIGRATION+"revert",undo)));
        assertEquals(3,db.queryForObject("SELECT count(*) FROM t_stage_visit WHERE application_id=?",Integer.class,id));
        assertEquals(3,db.queryForObject("SELECT version FROM t_application WHERE application_id=? AND flow_version=1",Integer.class,id));
        undo.put("requestId","second-undo");
        rejected(call(HR,MIGRATION+"revert",undo));
        db.update("UPDATE t_recruiting_assignment SET actions=replace(actions,',APPLICATION_MIGRATE,',',') WHERE employee_id=?",HR);
        rejected(call(HR,MIGRATION+"execute",move));
        assertEquals(2,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
    }

    @Test
    void migrationRechecksWholeBatchAndPreventsLaterUndo() throws Exception {
        var a = success(register("a"));
        var b = success(register("b"));
        long first = a.required("applicationId").asLong(), second = b.required("applicationId").asLong();
        publishCustom(false);
        permitMigration();
        var batch = migrationCommand("both",false,first,second);
        success(call(HR,"/application/pause",pauseInput(HR,b,"hold")));
        rejected(call(HR,MIGRATION+"execute",batch));
        assertEquals(0,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
        assertEquals(2,db.queryForObject("SELECT count(*) FROM t_application WHERE flow_version=1",Integer.class));
        var single = migrationCommand("race",false,first);
        var pair = concurrently(() -> call(HR,MIGRATION+"execute",single), () -> call(HR,MIGRATION+"execute",single));
        assertEquals(success(pair.get(0)),success(pair.get(1)));
        var undo = migrationCommand("undo",true,first);
        var move = command(a,"progress");
        move.put("visitId",success(pair.get(0)).required(0).required("targetVisitId").asLong());
        move.put("flowVersion",2);
        move.put("expectedVersion",2);
        move.put("targetStage","MEET");
        success(call(HR,"/application/advance",move));
        rejected(call(HR,MIGRATION+"revert",undo));
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
    }

    @Test
    void migrationReplaysTheOriginalAdvanceAndProtectsTheClock() throws Exception {
        var a = success(register("history"));
        var forward = command(a,"interview");
        forward.put("targetStage","INTERVIEW");
        var original = success(call(HR,"/application/advance",forward));
        publishCustom(false);
        permitMigration();
        long id = a.required("applicationId").asLong();
        var move = migrationCommand("move-interview",false,id);
        var result = success(call(HR,MIGRATION+"execute",move)).required(0);
        assertEquals(original,success(call(HR,"/application/advance",forward)));
        var undo = migrationCommand("undo-interview",true,id);
        long visit=result.required("targetVisitId").asLong();
        db.update("""
                INSERT INTO t_work_deadline(company_id,item_key,application_id,visit_id,due_at,calendar_version,updated_by)
                VALUES(?,?,?,?,'2030-01-01 09:00+08',1,?)
                """,company,"SCHEDULE-"+visit,id,visit,MANAGER);
        rejected(call(HR,MIGRATION+"revert",undo));
        var p=success(call(HR,MIGRATION+"revertPreview",Map.of("openingId",opening,"ids",List.of(id))));
        assertEquals("CHANGED",p.required("rows").required(0).required("blocker").asText());
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
    }

    @Test
    void migrationRejectsChangedGate() throws Exception {
        long id = success(register("app")).required("applicationId").asLong();
        publishCustom(true);
        permitMigration();
        var p = success(call(HR,MIGRATION+"preview",Map.of("openingId",opening,"ids",List.of(id))));
        assertFalse(p.required("allowed").asBoolean());
        assertEquals("GATE",p.required("rows").required(0).required("blocker").asText());
        assertEquals(0,db.queryForObject("SELECT count(*) FROM t_flow_migration_item",Integer.class));
    }
}
