package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.openats.modules.workbench.service.WorkbenchService;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class WorkbenchPostgresTest extends RecruitingPostgresFixture {
    private static final List<String> OWNER = List.of("OPENING_CREATE","OPENING_READ","APPLICATION_READ",
            "APPLICATION_REGISTER","APPLICATION_ADVANCE","RESUME_READ","INTERVIEW_SCHEDULE","INTERVIEW_ATTENDANCE",
            "OFFER_CREATE","OFFER_READ","SALARY_WRITE","OFFER_ISSUE","OFFER_RESPOND","OFFER_ARRIVAL",
            "OPENING_CONFIDENTIAL_READ","OPENING_CONFIDENTIALITY","APPLICATION_PAUSE","APPLICATION_RESUME");
    private static final List<String> LEAD = List.of("OPENING_READ","OPENING_REASSIGN","OFFER_REASSIGN");
    private static final long SUPERVISOR = WILDCARD;
    private long company, job, seat, ownerGrant;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role_menu(role_id,menu_id)
                SELECT 43001,menu_id FROM t_menu WHERE menu_id IN
                  (321,322,323,331,332,341,342,351,352,353,361,362,363,364,365,366,367,368,369,370,385,386)
                """, """
                INSERT INTO t_role_employee(role_id,employee_id) VALUES
                  (43001,41003),(43001,41004),(43001,41005),(43001,41008)
                """);
        startSession(BACKUP);
        startSession(OTHER);
        var approval = approval("main", MANAGER, List.of(EAST,WEST), List.of(MANAGER,HR,SUPERVISOR,OTHER,BACKUP));
        approval.setManagerEmployeeIds(List.of(SUPERVISOR));
        approval.setInterviewerEmployeeIds(List.of(OTHER,BACKUP));
        var allowed = new ArrayList<>(OWNER);
        allowed.addAll(List.of("INTERVIEW_RESULT","OPENING_REASSIGN","OFFER_REASSIGN"));
        approval.setActions(allowed);
        approval.setFields(List.of("CONTACT","SALARY"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approval));
        company = initialize().required("companyId").asLong();
        ownerGrant = assign(HR,"R04",OWNER);
        assign(BACKUP,"R04",OWNER);
        assign(OTHER,"R09",List.of("INTERVIEW_RESULT"));
        assign(SUPERVISOR,"R03",LEAD);
        var opened = success(call(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,
                "title","Desk Analyst","location","Office","ownerEmployeeId",HR,"seatCount",1,"requestId","open")));
        job = opened.required("openingId").asLong();
        seat = opened.required("seatIds").get(0).asLong();
    }

    @AfterEach
    void clean() {
        db.update("DELETE FROM t_message WHERE work_company_id IS NOT NULL");
        bean(OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_offer_action","DELETE FROM t_onboarding","DELETE FROM t_offer_response",
                "DELETE FROM t_offer_issue","DELETE FROM t_seat_occupation","DELETE FROM t_offer_content","DELETE FROM t_offer",
                "DELETE FROM t_interview_receipt","DELETE FROM t_interview_evaluation","DELETE FROM t_interview_participation",
                "DELETE FROM t_interview","DELETE FROM t_screen_round","DELETE FROM t_advance_receipt",
                "DELETE FROM t_stage_pause","DELETE FROM t_application_receipt","DELETE FROM t_stage_visit","DELETE FROM t_application",
                "DELETE FROM t_resume","DELETE FROM t_candidate","DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff","DELETE FROM t_opening_seat","DELETE FROM t_opening_period","DELETE FROM t_opening");
    }

    private long assign(long actor, String role, List<String> actions) throws Exception {
        var command = grant(company,role+"-"+actor);
        command.put("employeeId",actor);
        command.put("roleCode",role);
        command.put("actions",actions);
        command.put("fields","R04".equals(role) ? List.of("CONTACT","SALARY") : List.of());
        return success(send(MANAGER,"grant",command)).required("assignmentId").asLong();
    }

    private JsonNode call(long actor, String path, Map<String,?> body) throws Exception {
        return perform(actor,post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private long register(String key) throws Exception {
        return success(call(HR,"/application/register",Map.of("openingId",job,"requestId",key,"name","Candidate "+key,
                "email",key+"@example.invalid","resumeText","Confidential body","sourceCode","REFERRAL",
                "intentConfirmed",true,"evidenceRef","proof","appliedDate","2025-01-01","precision","DATE")))
                .required("applicationId").asLong();
    }

    private JsonNode query(long actor, String scope, Map<String,?> filters) throws Exception {
        var input = new HashMap<String,Object>(Map.of("scope",scope,"companyId",company,"pageNum",1,"pageSize",10));
        input.putAll(filters);
        return call(actor,"/workbench/queryPage",input);
    }

    private JsonNode mine(long actor, Map<String,?> filters) throws Exception {
        var page = success(query(actor,"MINE",filters));
        assertFalse(page.toString().contains("Confidential body"));
        assertFalse(page.toString().contains("@example.invalid"));
        return page;
    }

    private JsonNode only(long actor, String kind) throws Exception {
        var page = mine(actor,Map.of("kind",kind,"status","PENDING"));
        assertEquals(1,page.required("total").asInt(),page::toString);
        assertEquals(1,page.required("counts").required("pending").asInt());
        return page.required("list").get(0);
    }

    private long visit(long id, String stage) {
        return db.queryForObject("""
                SELECT visit_id FROM t_stage_visit WHERE application_id=? AND stage=? AND flow_version=1 AND exited_at IS NULL
                """,Long.class,id,stage);
    }

    private JsonNode advance(long actor, long id) throws Exception {
        return call(actor,"/application/advance",Map.of("applicationId",id,"expectedVersion",1,
                "flowVersion",1,"visitId",visit(id,"SCREENING"),
                "targetStage","INTERVIEW","requestId","move-"+id));
    }

    private JsonNode schedule(long actor, long id) throws Exception {
        return success(call(actor,"/interview/schedule",Map.of("applicationId",id,"expectedVersion",2,
                "flowVersion",1,"visitId",visit(id,"INTERVIEW"),
                "interviewerEmployeeId",OTHER,"zoneId","Asia/Shanghai","startLocal","2025-01-02T10:00:00",
                "endLocal","2025-01-02T11:00:00","location","room","requestId","plan")));
    }

    @Test
    void perspectiveAndHandoff() throws Exception {
        long first = register("one");
        long second = register("two");
        denied(query(HR,"TEAM",Map.of()));
        denied(query(ADMIN,"TEAM",Map.of()));
        assertEquals(0,mine(ADMIN,Map.of()).required("total").asInt());
        assertEquals(0,mine(BACKUP,Map.of()).required("total").asInt());
        assertEquals(0,mine(HR,Map.of("companyId",company+1)).required("total").asInt());
        var page = mine(HR,Map.of("pageSize",1,"keyword","desk analyst"));
        assertEquals(2,page.required("total").asInt());
        assertEquals(1,page.required("list").size());
        assertNotEquals(page.required("list"),mine(HR,Map.of("pageNum",2,"pageSize",1)).required("list"));
        var team = success(query(SUPERVISOR,"TEAM",Map.of("ownerId",HR)));
        assertEquals(2,team.required("total").asInt());
        assertFalse(team.toString().contains("Candidate"));
        assertTrue(team.findValues("applicationId").isEmpty());
        assertEquals(0,success(query(SUPERVISOR,"TEAM",Map.of("keyword","Candidate one"))).required("total").asInt());
        success(advance(HR,first));
        var planned = schedule(HR,first);
        var date = Map.of("from","2025-01-02T02:00:00Z","to","2025-01-02T03:00:00Z","keyword","one");
        var agenda = mine(HR,date);
        assertEquals(1,agenda.required("total").asInt());
        assertEquals(agenda.required("list"),agenda.required("calendar"));
        var key = agenda.required("list").get(0).required("itemKey").asText();
        assertFalse(only(OTHER,"INTERVIEW").required("canAct").asBoolean());
        assertEquals(1,success(query(SUPERVISOR,"TEAM",Map.of("ownerId",HR,"kind","INTERVIEW")))
                .required("calendar").size());
        var transfer = Map.of("openingId",job,"ownerEmployeeId",BACKUP,
                "previousAssignmentId",ownerGrant,"expectedVersion",1,"requestId","handoff","reason","transfer");
        assertEquals(1,db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id=353"));
        try {
            assertEquals(30001,call(SUPERVISOR,"/opening/reassign",transfer).required("code").asInt());
            assertEquals(0,count("SELECT count(*) FROM t_opening_handoff"));
        } finally {
            db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,353)");
        }
        success(call(SUPERVISOR,"/opening/reassign",transfer));
        for (var filter : List.of(Map.<String,String>of(),date,Map.of("itemKey",key))) {
            var hidden = mine(HR,filter);
            assertEquals(0,hidden.required("total").asInt());
            assertEquals(0,hidden.required("counts").required("pending").asInt());
            assertTrue(hidden.required("owners").isEmpty());
            assertTrue(hidden.required("calendar").isEmpty());
            assertFalse(hidden.toString().contains("Analyst"));
        }
        var focus = Map.of("openingId",job,"applicationId",first,"capability","SCHEDULE","pageNum",1,"pageSize",10);
        denied(call(HR,"/application/queryPage",focus));
        assertEquals(1,success(call(BACKUP,"/application/queryPage",focus)).required("total").asInt());
        assertEquals(1,mine(BACKUP,Map.of("itemKey",key)).required("total").asInt());
        assertEquals(0,success(query(SUPERVISOR,"TEAM",Map.of("ownerId",HR))).required("total").asInt());
        denied(advance(HR,second));
        success(advance(BACKUP,second));
        var body = Map.of("participationId",planned.required("participationId").asLong(),"expectedVersion",1,
                "requestId","present","operation","ATTENDANCE","attendance","PRESENT","actualAt","2025-01-02T02:05:00Z");
        denied(call(HR,"/interview/result",body));
        success(call(BACKUP,"/interview/result",body));
        assertEquals(HR,db.queryForObject("SELECT scheduled_by FROM t_interview",Long.class));
        assertEquals(BACKUP,db.queryForObject("SELECT recorded_by FROM t_interview",Long.class));
        assertEquals("DONE",mine(BACKUP,Map.of("itemKey",key)).required("list").get(0).required("status").asText());
    }

    @Test
    void managerialScopeIsDepartmentLimitedAndHidesConfidentialVacancies() throws Exception {
        register("private");
        var team = success(query(SUPERVISOR,"TEAM",Map.of()));
        assertEquals(1,team.required("total").asInt());
        assertTrue(team.required("canViewTeam").asBoolean());
        db.update("UPDATE t_opening SET confidential=true WHERE opening_id=?",job);
        var filtered = success(query(SUPERVISOR,"TEAM",Map.of("keyword","Analyst")));
        assertEquals(0,filtered.required("total").asInt());
        assertTrue(filtered.required("owners").isEmpty());
        assertEquals(1,mine(HR,Map.of()).required("total").asInt());
        db.update("UPDATE t_opening SET confidential=false WHERE opening_id=?",job);
        db.update("UPDATE t_recruiting_assignment SET department_id=? WHERE employee_id=? AND role_code='R03'",EAST,SUPERVISOR);
        assertEquals(0,success(query(SUPERVISOR,"TEAM",Map.of())).required("total").asInt());
        db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id=321");
        denied(query(SUPERVISOR,"TEAM",Map.of()));
    }

    @Test
    void deadlineRequiresManagerAndFreezesAcrossPause() throws Exception {
        register("time");
        var row = only(HR,"SCREENING");
        var key = row.required("itemKey").asText();
        var path = "/workbench/deadline";
        var zone = ZoneId.of("Asia/Shanghai");
        var monday = java.time.LocalDate.now(zone).with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
        var deadline = monday.atTime(15,0).atZone(zone).toInstant();
        var input = new HashMap<String,Object>(Map.of("companyId",company,"itemKey",key,"ownerId",HR,"dueAt",deadline.toString()));
        assertFalse(row.hasNonNull("dueAt"));
        assertFalse(success(query(SUPERVISOR,"TEAM",Map.of())).required("list").get(0).required("canSetDeadline").asBoolean());
        denied(call(SUPERVISOR,path,input));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,318)");
        denied(call(BACKUP,path,input));
        denied(call(HR,path,input));
        input.put("ownerId",OTHER);
        denied(call(SUPERVISOR,path,input));
        input.put("ownerId",HR);
        input.put("dueAt",deadline.minusSeconds(86400).toString());
        assertEquals(30001,call(SUPERVISOR,path,input).required("code").asInt());
        assertEquals(0,count("SELECT count(*) FROM t_work_deadline"));
        input.put("dueAt",deadline.toString());
        assertEquals(0,call(SUPERVISOR,path,input).required("code").asInt());
        assertEquals(0,call(SUPERVISOR,path,input).required("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_work_deadline WHERE version=1 AND calendar_version=1"));
        var team = success(query(SUPERVISOR,"TEAM",Map.of())).required("calendar").get(0);
        assertTrue(team.required("canSetDeadline").asBoolean());
        assertTrue(team.required("canRemind").asBoolean());
        assertEquals(deadline,Instant.parse(team.required("dueAt").asText()));
        assertTrue(team.required("remainingMinutes").asLong()>0);
        input.put("dueAt",deadline.plusSeconds(3600).toString());
        assertEquals(30001,call(SUPERVISOR,path,input).required("code").asInt());
        input.put("expectedDueAt",deadline.toString());
        assertEquals(0,call(SUPERVISOR,path,input).required("code").asInt());
        pauseAndResume(row,1,monday.toString(),input,true);
        assertEquals(1,count("SELECT count(*) FROM t_work_deadline WHERE remaining_ms IS NULL AND paused_at IS NULL AND version=4"));
        var expired = Instant.parse("2025-01-02T02:00:00Z");
        db.update("UPDATE t_work_deadline SET due_at=?",java.sql.Timestamp.from(expired));
        pauseAndResume(row,3,monday.toString(),input,false);
        var overdue = mine(HR,Map.of("status","OVERDUE"));
        assertEquals(1,overdue.required("counts").required("overdue").asInt());
        assertEquals(expired,Instant.parse(overdue.required("list").get(0).required("dueAt").asText()));
        assertEquals(2,db.queryForObject("SELECT count(*) FROM t_stage_pause WHERE review_date=?",Integer.class,monday));
        db.update("DELETE FROM t_work_deadline");
        pauseAndResume(row,5,monday.toString(),input,null);
        assertFalse(only(HR,"SCREENING").hasNonNull("dueAt"));
        assertEquals(0,count("SELECT count(*) FROM t_work_deadline"));
    }

    private void pauseAndResume(JsonNode row, int version, String reviewDate, Map<String,Object> deadline,
                                Boolean timeLeft) throws Exception {
        var body = new HashMap<String,Object>(Map.of("applicationId",row.required("applicationId").asLong(),
                "visitId",row.required("visitId").asLong(),"flowVersion",row.required("flowVersion").asInt(),
                "expectedVersion",version,"requestId","pause"+version));
        var pause = new HashMap<>(body);
        pause.putAll(Map.of("handlerAssignmentId",ownerGrant,"reasonCode","OTHER","reasonNote","Time",
                "resumeCondition","Confirmed","reviewDate",reviewDate,"dispositions",List.of()));
        var paused = success(call(HR,"/application/pause",pause));
        assertEquals(paused,success(call(HR,"/application/pause",pause)));
        assertEquals(0,mine(HR,Map.of()).required("total").asInt());
        denied(call(SUPERVISOR,"/workbench/deadline",deadline));
        if (timeLeft!=null) {
            var remaining = db.queryForObject("SELECT remaining_ms FROM t_work_deadline WHERE paused_at IS NOT NULL",Long.class);
            assertEquals(timeLeft,remaining>0);
        }
        body.putAll(Map.of("expectedVersion",version+1,"requestId","resume"+version,
                "pauseId",paused.required("pauseId").asLong(),"evidenceRef","confirmed"));
        var resumed = success(call(HR,"/application/resume",body));
        assertEquals(resumed,success(call(HR,"/application/resume",body)));
    }

    @Test
    void sixSourcesAndIsolation() throws Exception {
        long pending = register("screen");
        assertEquals(pending,only(HR,"SCREENING").required("applicationId").asLong());
        var panel = "/application/screen/panel/"+pending;
        var first = success(call(HR,panel,Map.of()));
        success(call(HR,"/application/screen/dispatch",Map.of("applicationId",pending,
                "visitId",first.required("visitId").asLong(),"resumeId",first.required("resumeId").asLong(),
                "roundId",0,"employees",List.of(BACKUP),"summary",List.of("软件开发"),"approved",true)));
        var anonymous = only(BACKUP,"SCREENING");
        assertTrue(anonymous.hasNonNull("taskId"));
        assertFalse(anonymous.hasNonNull("applicationId"));
        assertFalse(anonymous.toString().contains("Candidate"));
        assertEquals(0,mine(BACKUP,Map.of("keyword","Analyst")).required("total").asInt());
        var review = success(call(HR,panel,Map.of())).required("history").get(0).required("round");
        success(call(HR,"/application/screen/review",Map.of("applicationId",pending,
                "roundId",review.required("roundId").asLong(),"decision","RETURN","basis","请补充证明")));
        assertEquals(pending,only(HR,"SUPPLEMENT").required("applicationId").asLong());
        assertEquals(0,mine(BACKUP,Map.of()).required("total").asInt());

        long id = register("interview");
        success(advance(HR,id));
        assertFalse(only(HR,"INTERVIEW").hasNonNull("interviewId"));
        var planned = schedule(HR,id);
        long participant = planned.required("participationId").asLong();
        var agenda = Map.of("companyId",company,"interviewId",planned.required("interviewId").asLong(),"pageNum",1,"pageSize",10);
        assertEquals(1,success(call(OTHER,"/interview/queryPage",agenda)).required("total").asInt());
        success(call(HR,"/interview/result",Map.of("participationId",participant,"expectedVersion",1,"requestId","present",
                "operation","ATTENDANCE","attendance","PRESENT","actualAt","2025-01-02T02:05:00Z")));
        var scoring = only(OTHER,"REVIEW");
        assertEquals(participant,scoring.required("participationId").asLong());
        assertTrue(scoring.required("canAct").asBoolean());
        success(call(OTHER,"/interview/result",Map.of("participationId",participant,"expectedVersion",2,
                "requestId","score","operation","EVALUATION","score",5,"conclusion","Private evidence")));
        assertEquals(0,mine(OTHER,Map.of("status","PENDING")).required("total").asInt());
        assertFalse(mine(OTHER,Map.of()).toString().contains("Private evidence"));
        issueAndArrive(id);
        var allowed = bean(WorkbenchService.class).items(HR,company,false);
        assertEquals(mine(HR,Map.of()).required("total").asInt(),allowed.size());
        db.update("DELETE FROM t_role_menu WHERE role_id=43001 AND menu_id=351");
        assertEquals(0,mine(OTHER,Map.of()).required("total").asInt());
        assertTrue(bean(WorkbenchService.class).items(OTHER,company,false).isEmpty());
    }

    private void issueAndArrive(long id) throws Exception {
        var rule = new OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(WEST);
        rule.setVersion("v1");
        rule.setApprovalMode("EXEMPT");
        rule.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(rule));
        var saved = success(call(HR,"/offer/create",Map.of("applicationId",id,"expectedVersion",2,"seatId",seat,
                "flowVersion",1,"visitId",visit(id,"INTERVIEW"),
                "amount","12345.67","currency","EUR","period","YEAR","agreedDate","2035-03-12","requestId","draft")));
        long offer = saved.required("offerId").asLong();
        var item = only(HR,"OFFER");
        assertEquals(offer,item.required("offerId").asLong());
        assertFalse(item.toString().contains("12345.67"));
        var issued = success(call(HR,"/offer/issue",Map.of("offerId",offer,"expectedVersion",1,"contentVersion",1,
                "ruleVersion","v1","requestId","issue")));
        var reply = Map.of("offerId",offer,"occupationId",issued.required("occupationId").asLong(),"contentVersion",1,
                "expectedVersion",2,"requestId","accept","evidence","fixture","decision","ACCEPT",
                "issueSeq",1,"respondedAt",issued.required("issuedAt").asText());
        success(call(HR,"/offer/respondOffline",reply));
        var arrival = only(HR,"ARRIVAL");
        assertEquals(offer,arrival.required("offerId").asLong());
        assertEquals(1,mine(HR,Map.of("kind","ARRIVAL")).required("calendar").size());
        var actual = Instant.parse(issued.required("issuedAt").asText()).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
        success(call(HR,"/offer/confirmArrival",Map.of("offerId",offer,"occupationId",issued.required("occupationId").asLong(),
                "contentVersion",1,"expectedVersion",3,"requestId","arrive","evidence","fixture",
                "onboardingId",db.queryForObject("SELECT onboarding_id FROM t_onboarding WHERE offer_id=?",Long.class,offer),
                "actualDate",actual.toString())));
        assertEquals(1,mine(HR,Map.of("kind","ARRIVAL","status","DONE")).required("total").asInt());
    }

    private JsonNode inbox(long actor) throws Exception {
        return success(call(actor,"/support/message/queryMyMessage",Map.of("pageNum",1,"pageSize",20,
                "receiverUserId",HR,"personal",true))).required("list");
    }

    private int unread(long actor) throws Exception {
        return success(perform(actor,get("/support/message/getUnreadCount"))).asInt();
    }

    @Test
    void dailyAndManualMessagesFollowTheActiveOwner() throws Exception {
        long id = register("messages");
        var row = only(HR,"SCREENING");
        String key = row.required("itemKey").asText();
        String path = "/workbench/remind";
        var command = Map.of("itemKey",key,"companyId",company,"ownerId",HR,"requestId",java.util.UUID.randomUUID().toString());
        denied(call(SUPERVISOR,path,command));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,318)");
        denied(audited(OTHER,post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(command)),
                null,key,command.get("requestId").toString()));
        var scanner = bean(org.openats.modules.workbench.service.ReminderService.class);
        var moment = Instant.parse("2038-05-03T15:59:59Z");
        scanner.scan(moment);
        assertEquals(0,unread(HR));
        assertEquals(0,audited(SUPERVISOR,post(path).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(command)),null,key,command.get("requestId").toString()).required("code").asInt());
        assertEquals(0,call(SUPERVISOR,path,command).required("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_message WHERE reminded_by="+SUPERVISOR));
        assertEquals(0,inbox(OTHER).size());
        assertEquals(1,unread(HR));
        var message = inbox(HR).get(0);
        assertEquals(key,message.required("dataId").asText());
        assertEquals(company,message.required("workCompanyId").asLong());
        assertFalse(message.toString().contains("Candidate"));
        var read = "/support/message/read/"+message.required("messageId").asLong();
        var admin = success(call(ADMIN,"/message/query",Map.of("pageNum",1,"pageSize",10,"receiverUserId",HR,
                "receiverUserType",1,"personal",true)));
        assertEquals(0,admin.required("list").size());
        assertEquals(0,perform(ADMIN,get("/message/delete/"+message.required("messageId").asLong())).required("code").asInt());
        perform(OTHER,get(read));
        assertEquals(1,unread(HR));
        perform(HR,get(read));
        assertEquals(0,unread(HR));
        assertTrue(only(HR,"SCREENING").required("canAct").asBoolean());

        var due = Map.of("itemKey",key,"companyId",company,"ownerId",HR,"dueAt","2038-05-03T10:00:00Z");
        assertEquals(0,call(SUPERVISOR,"/workbench/deadline",due).required("code").asInt());
        scanner.scan(moment.minusSeconds(21600));
        assertEquals(0,unread(HR));
        var one = java.util.concurrent.CompletableFuture.runAsync(() -> scanner.scan(moment));
        scanner.scan(moment);
        one.join();
        // Simulate a freshly started worker. Deduplication must survive with only database state.
        var restarted = new org.openats.modules.workbench.service.ReminderService(
                bean(org.springframework.transaction.PlatformTransactionManager.class),
                bean(org.openats.common.model.CurrentStaff.class),bean(WorkbenchService.class),
                bean(org.openats.modules.workbench.mapper.WorkbenchMapper.class),
                bean(org.openats.modules.workbench.mapper.ReminderMapper.class),
                bean(org.openats.modules.notification.api.WorkMessages.class));
        restarted.scan(moment);
        assertEquals(1,unread(HR));
        assertEquals(2,inbox(HR).size());
        long prior = db.queryForObject("SELECT message_id FROM t_message WHERE reminder_day IS NOT NULL",Long.class);
        success(call(SUPERVISOR,"/opening/reassign",Map.of("openingId",job,"ownerEmployeeId",BACKUP,
                "previousAssignmentId",ownerGrant,"expectedVersion",1,"requestId","handoff","reason","transfer")));
        denied(call(SUPERVISOR,path,command));
        var changed = new HashMap<String,Object>(command);
        changed.put("ownerId",BACKUP);
        assertNotEquals(0,call(SUPERVISOR,path,changed).required("code").asInt());
        assertEquals(0,unread(HR));
        assertEquals(0,inbox(HR).size());
        perform(HR,get("/support/message/read/"+prior));
        assertEquals(0,count("SELECT count(*) FROM t_message WHERE read_flag AND message_id="+prior));
        scanner.scan(moment);
        assertEquals(0,unread(BACKUP));
        scanner.scan(moment.plusSeconds(1));
        assertEquals(1,unread(BACKUP));
        assertEquals(2,count("SELECT count(*) FROM t_message WHERE reminder_day IS NOT NULL"));
        success(advance(BACKUP,id));
        assertEquals(0,inbox(BACKUP).size());
        assertEquals(0,unread(BACKUP));
        scanner.scan(moment.plusSeconds(86401));
        assertEquals(2,count("SELECT count(*) FROM t_message WHERE reminder_day IS NOT NULL"));
        denied(call(SUPERVISOR,path,changed));
    }
}
