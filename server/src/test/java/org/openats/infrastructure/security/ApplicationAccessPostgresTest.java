package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T04. Disposable companies and real staff sessions. No external ATS, files or mail. */
class ApplicationAccessPostgresTest extends RecruitingPostgresFixture {
    private static final String CONTACT = "applicant@example.invalid";
    private static final String PHONE = "00012345678";
    private static final String TEXT = "Private résumé " + CONTACT;
    private static final List<String> FULL = List.of("OPENING_CREATE", "OPENING_READ",
            "APPLICATION_READ", "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE", "APPLICATION_ADVANCE",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");
    private long company;
    private long opening;
    private JsonNode firstAssignment;
    private JsonNode firstOpening;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43004,'Intake','intake')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43004,321),(43004,322),(43004,323),(43004,370),(43004,371),(43004,372),(43004,331),(43004,332),(43004,333),(43004,334),(43004,341),(43004,342)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43004,41003),(43004,41004),(43004,41008)
                """);
        startSession(OTHER);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP));
        approved.setManagerEmployeeIds(List.of(BACKUP));
        var actions = new java.util.ArrayList<>(FULL);
        actions.add("OPENING_REASSIGN");
        actions.addAll(List.of("TEAM_COLLABORATE","SCREEN_EVALUATE","DEPARTMENT_TOTALS"));
        approved.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved));
        company = initialize().required("companyId").asLong();
        firstAssignment = assign(HR, FULL, true);
        firstOpening = create(HR);
        opening = firstOpening.required("openingId").asLong();
    }

    private JsonNode assign(long actor, List<String> actions, boolean contact) throws Exception {
        var input = grant(company, "access-" + actor);
        input.put("employeeId", actor);
        input.put("actions", actions);
        input.put("fields", contact ? List.of("CONTACT") : List.of());
        if (actor == BACKUP) input.put("roleCode", "R03");
        return success(send(MANAGER, "grant", input));
    }

    @Test
    void teamBoundaries() throws Exception {
        var root="/opening/team/";
        var query=Map.of("companyId",company,"openingId",opening);
        var cmd=new HashMap<String,Object>(Map.of("openingId",opening,"expectedVersion",1,"kind","COMMENT",
                "target",OTHER,"body","team-only","requestId","mention"));
        denied(submit(HR,root+"write",cmd));
        db.update("UPDATE t_recruiting_assignment SET actions=actions||',TEAM_COLLABORATE' WHERE assignment_id=?",
                firstAssignment.required("assignmentId").asLong());
        var colleague=grant(company,"reviewer");
        colleague.put("employeeId",OTHER);
        colleague.put("fields",List.of());
        colleague.put("actions",List.of("TEAM_COLLABORATE"));
        colleague.put("roleCode","R07");
        success(send(MANAGER,"grant",colleague));
        denied(submit(OTHER,root+"thread",query));
        denied(submit(HR,root+"write",cmd));
        var member=Map.of("openingId",opening,"expectedVersion",1,"kind","MEMBER","target",OTHER,
                "requestId","join","endsAt","2099-01-01T00:00:00Z");
        db.update("DELETE FROM t_role_employee WHERE role_id=43004 AND employee_id=?",OTHER);
        denied(submit(HR,root+"write",member));
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES(43004,?)",OTHER);
        var membership=success(submit(HR,root+"write",member)).asLong();
        assertEquals(membership,success(submit(HR,root+"write",member)).asLong());
        success(submit(HR,root+"write",cmd));
        assertTrue(success(submit(OTHER,root+"thread",query)).toString().contains("team-only"));
        assertEquals(1,success(submit(OTHER,root+"overview",query)).path("jobs").size());
        var cancel=Map.of("openingId",opening,"itemId",membership,"version",1);
        denied(submit(OTHER,root+"close",cancel));
        success(submit(HR,root+"close",cancel));
        denied(submit(OTHER,root+"thread",query));
        assertEquals(2,count("SELECT count(*) FROM t_team_item"));
        var batch=Map.of("batchId","shift","preview",true,"items",List.of(Map.of("openingId",opening,
                "ownerEmployeeId",OTHER,"previousAssignmentId",firstAssignment.get("assignmentId").asLong(),
                "expectedVersion",1,"requestId","handoff","reason","shift")));
        assertFalse(success(submit(HR,root+"handoff",batch)).get(0).path("allowed").asBoolean());
    }

    @Test
    void delegationAndHandoffRequireLiveAuthority() throws Exception {
        var root="/opening/team/";
        var scope=new java.util.ArrayList<>(FULL);
        scope.add("TEAM_COLLABORATE");
        var second=assign(OTHER,scope,true);
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN","TEAM_COLLABORATE"),false);
        long original=firstAssignment.get("assignmentId").asLong();
        db.update("UPDATE t_recruiting_assignment SET actions=actions||',TEAM_COLLABORATE' WHERE assignment_id=?",original);
        long app=add("single");
        var query=Map.of("companyId",company,"openingId",opening,"applicationId",app);
        var share=new HashMap<String,Object>(Map.of("openingId",opening,"applicationId",app,"kind","READER",
                "expectedVersion",1,"requestId","limited","target",OTHER,"endsAt","2099-01-01T00:00:00Z"));
        success(submit(HR,root+"write",share));
        success(submit(OTHER,root+"thread",query));
        denied(submit(OTHER,root+"thread",Map.of("companyId",company,"openingId",opening)));
        share.put("kind","TASK");
        share.put("requestId","task");
        share.put("body","check");
        share.put("endsAt","2098-01-01T00:00:00Z");
        long task=success(submit(HR,root+"write",share)).asLong();
        var close=Map.of("openingId",opening,"applicationId",app,"itemId",task,"version",1);
        denied(submit(BACKUP,root+"close",close));
        share.put("target",BACKUP);
        share.put("requestId","delegate");
        share.put("kind","DELEGATE");
        share.put("body",Long.toString(task));
        share.put("endsAt","2097-01-01T00:00:00Z");
        share.put("startsAt","2096-01-01T00:00:00Z");
        success(submit(OTHER,root+"write",share));
        denied(submit(BACKUP,root+"close",close));
        db.update("UPDATE t_team_item SET starts_at=clock_timestamp()-interval '1 hour' WHERE kind='DELEGATE'");
        db.update("UPDATE t_team_item SET ends_at=statement_timestamp() WHERE kind='DELEGATE'");
        denied(submit(BACKUP,root+"close",close));
        assertEquals(1,count("SELECT count(*) FROM t_team_item WHERE kind='TASK' AND closed_at IS NULL"));
        share.put("requestId","delegate-renewed");
        share.remove("startsAt");
        success(submit(OTHER,root+"write",share));
        success(submit(BACKUP,root+"close",close));
        var handoff=new HashMap<String,Object>(Map.of("batchId","team","preview",true,"items",List.of(Map.of(
                "openingId",opening,"ownerEmployeeId",OTHER,"previousAssignmentId",original,
                "expectedVersion",1,"requestId","handover","reason","transfer"))));
        var preview=success(submit(BACKUP,root+"handoff",handoff));
        assertTrue(preview.get(0).path("allowed").asBoolean(),preview.toString());
        assertEquals(0,count("SELECT count(*) FROM t_opening_handoff"));
        handoff.put("preview",false);
        var outcome=success(submit(BACKUP,root+"handoff",handoff));
        assertTrue(outcome.get(0).path("allowed").asBoolean(),outcome.toString());
        assertEquals(outcome,success(submit(BACKUP,root+"handoff",handoff)));
        assertEquals(1,count("SELECT count(*) FROM t_opening_handoff"));
        denied(submit(HR,root+"thread",query));
        assertEquals(0,count("SELECT count(*) FROM t_team_item WHERE kind='READER' AND closed_at IS NULL"));
        assertEquals(1,success(submit(BACKUP,root+"overview",query)).get("receipts").size());
        var back=Map.of("batchId","return","preview",false,"items",List.of(Map.of(
                "openingId",opening,"ownerEmployeeId",HR,"previousAssignmentId",second.get("assignmentId").asLong(),
                "expectedVersion",2,"requestId","back","reason","return")));
        var returned=success(submit(BACKUP,root+"handoff",back));
        assertTrue(returned.get(0).path("allowed").asBoolean(),returned.toString());
        denied(submit(OTHER,root+"thread",query));
    }

    @Test
    void batchHandoffRechecksEveryOpeningAndLeavesStaleItemsPending() throws Exception {
        assign(OTHER,FULL,true);
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN"),false);
        long later=success(submit(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,
                "title","Second opening","location","West","ownerEmployeeId",HR,"seatCount",1,
                "requestId","job-two"))).required("openingId").asLong();
        var moves=List.of(opening,later).stream().map(id -> Map.of("openingId",id,"ownerEmployeeId",OTHER,
                "previousAssignmentId",firstAssignment.get("assignmentId").asLong(),
                "expectedVersion",1,"requestId","move-"+id,"reason","change")).toList();
        String endpoint="/opening/team/handoff";
        var batch=new HashMap<String,Object>(Map.of("batchId","two","items",moves,"preview",true));
        var preview=success(submit(BACKUP,endpoint,batch));
        assertEquals(2,preview.size());
        assertTrue(preview.get(0).get("allowed").asBoolean() && preview.get(1).get("allowed").asBoolean());
        db.update("UPDATE t_opening SET version=version+1 WHERE opening_id=?",later);
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=?",HR);
        try {
            var pending=success(submit(BACKUP,"/opening/team/overview",Map.of("companyId",company)));
            assertEquals(2,pending.findValues("needsOwner").stream().filter(JsonNode::asBoolean).count());
            batch.put("preview",false);
            var results=success(submit(BACKUP,endpoint,batch));
            assertEquals("DONE",results.get(0).get("state").asText(),results.toString());
            assertEquals("RECHECK",results.get(1).get("state").asText());
            assertEquals(results,success(submit(BACKUP,endpoint,batch)));
            assertEquals(1,count("SELECT count(*) FROM t_opening_handoff"));
            assertEquals(1,count("SELECT count(*) FROM t_opening_seat WHERE owner_employee_id=41004"));
            assertEquals(1,count("SELECT count(*) FROM t_opening_seat WHERE owner_employee_id=41003"));
            assertEquals(1,success(submit(BACKUP,"/opening/team/overview",Map.of("companyId",company)))
                    .findValues("needsOwner").stream().filter(JsonNode::asBoolean).count());
        } finally {
            db.update("UPDATE t_employee SET disabled_flag=false WHERE employee_id=?",HR);
        }
    }

    @Test
    void teamFollowAndReplacement() throws Exception {
        var root="/opening/team/";
        db.update("UPDATE t_recruiting_assignment SET actions=actions||',TEAM_COLLABORATE' WHERE assignment_id=?",
                firstAssignment.required("assignmentId").asLong());
        assign(OTHER,List.of("OPENING_READ","TEAM_COLLABORATE"),false);
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN","TEAM_COLLABORATE"),false);
        var query=Map.of("companyId",company,"openingId",opening);
        var item=new HashMap<String,Object>(Map.of("openingId",opening,"kind","MEMBER","expectedVersion",1,
                "target",OTHER,"endsAt","2099-01-01T00:00:00Z","requestId","member"));
        var membership=success(submit(HR,root+"write",item)).asLong();
        var follow=Map.of("openingId",opening,"kind","FOLLOW","expectedVersion",1,"requestId","subscribe");
        var subscription=success(submit(OTHER,root+"write",follow)).asLong();
        success(submit(HR,root+"write",Map.of("openingId",opening,"kind","COMMENT","expectedVersion",1,
                "requestId","note","body","internal")));
        assertEquals(1,success(submit(OTHER,root+"overview",query)).get("jobs").get(0).get("pending").asInt());
        success(submit(OTHER,root+"close",Map.of("openingId",opening,"itemId",subscription,"version",1)));
        assertEquals(0,success(submit(OTHER,root+"overview",query)).get("jobs").get(0).get("pending").asInt());
        item.put("kind","TASK");
        item.put("requestId","first");
        item.put("body","check");
        var previous=success(submit(HR,root+"write",item)).asLong();
        success(submit(HR,root+"close",Map.of("openingId",opening,"itemId",membership,"version",1)));
        denied(submit(OTHER,root+"thread",query));
        assertTrue(success(submit(HR,root+"thread",query)).findValue("unassigned").asBoolean());
        item.put("replaceTask",previous);
        item.put("target",BACKUP);
        item.put("requestId","replacement");
        item.put("taskVersion",2);
        assertNotEquals(0,submit(HR,root+"write",item).get("code").asInt());
        item.put("taskVersion",1);
        var next=success(submit(HR,root+"write",item));
        assertEquals(next,success(submit(HR,root+"write",item)));
        assertEquals(1,count("SELECT count(*) FROM t_team_item WHERE kind='TASK' AND closed_at IS NULL"));
        success(submit(BACKUP,root+"close",Map.of("openingId",opening,"itemId",next,"version",1)));
    }

    @Test
    void dedicatedSummaryAndScreenRoles() throws Exception {
        var form=grant(company,"summary");
        form.put("employeeId",OTHER);
        form.put("fields",List.of());
        form.put("actions",List.of("DEPARTMENT_TOTALS"));
        form.put("roleCode","R06");
        success(send(MANAGER,"grant",form));
        long app=add("review");
        var query=Map.of("companyId",company,"openingId",opening);
        var overview=success(submit(OTHER,"/opening/team/overview",query));
        assertEquals(1,overview.path("totals").get(0).path("applications").asInt());
        assertEquals(0,overview.path("jobs").size());
        assertFalse(overview.toString().contains("applicationId"));
        denied(submit(OTHER,"/opening/team/thread",query));
        form.put("roleCode","R08");
        form.put("actions",List.of("SCREEN_EVALUATE"));
        form.put("requestId","screen-grant");
        success(send(MANAGER,"grant",form));
        var panel=success(submit(HR,"/application/screen/panel/"+app,Map.of()));
        success(submit(HR,"/application/screen/dispatch",Map.of("applicationId",app,"visitId",panel.get("visitId"),
                "resumeId",panel.get("resumeId"),"roundId",0,"employees",List.of(OTHER),"summary",List.of("数据分析"),"approved",true)));
        var task=success(submit(OTHER,"/application/screen/mine",Map.of())).get(0);
        assertFalse(task.has("applicationId") || task.has("name") || task.toString().contains(CONTACT));
        denied(submit(OTHER,"/application/screen/panel/"+app,Map.of()));
        success(submit(OTHER,"/application/screen/rate",Map.of("taskId",task.get("taskId"),"version",1,
                "score",5,"comment","reviewed","submit",true)));
    }

    @AfterEach
    void cleanApplications() {
        db.batchUpdate("DELETE FROM t_report_snapshot","DELETE FROM t_stage_pause");
        db.batchUpdate("DELETE FROM t_referral_reward","DELETE FROM t_referral_decision","DELETE FROM t_referral",
                "DELETE FROM t_talent_invite","DELETE FROM t_talent_access","DELETE FROM t_talent_member",
                "DELETE FROM t_screen_round","DELETE FROM t_application_supplement","DELETE FROM t_resume WHERE portal_access_id IN (SELECT access_id FROM t_portal_access WHERE application_id IS NOT NULL) AND resume_id NOT IN (SELECT resume_id FROM t_application)", "UPDATE t_portal_access p SET application_id=NULL, publication_id=i.publication_id,expires_at=now() FROM t_portal_intake i WHERE p.access_id=i.access_id",
                "DELETE FROM t_portal_access WHERE application_id IS NOT NULL", "DELETE FROM t_advance_receipt", "DELETE FROM t_application_reader",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_resume_asset", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_portal_access","DELETE FROM t_opening_publication","DELETE FROM t_form_revision","UPDATE t_opening SET jd_revision_no=NULL",
                "DELETE FROM t_opening_jd_revision",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43004", "DELETE FROM t_role_menu WHERE role_id=43004",
                "DELETE FROM t_role WHERE role_id=43004");
    }

    private JsonNode submit(long actor, String path, Map<String, ?> input) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    private JsonNode create(long owner) throws Exception {
        return success(submit(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "create-" + owner)));
    }

    private Map<String, Object> input(String key) {
        var form = new HashMap<String, Object>(Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
                "phone", PHONE, "email", CONTACT, "resumeText", TEXT, "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "confirmed-" + key, "appliedDate", "2025-01-02"));
        form.put("precision", "DATE");
        return form;
    }

    private JsonNode register(long actor, Map<String, Object> input) throws Exception {
        return submit(actor, "/application/register", input);
    }

    private JsonNode portal(String action, String session, Map<String, ?> body) throws Exception {
        var request = post("/portal/" + action).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body));
        if (session != null) request.header("X-Portal-Session", session);
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    private String verifiedDraft(long publication, List<String> proofs) throws Exception {
        return verifiedDraft(publication,proofs,"web@example.invalid");
    }

    private String verifiedDraft(long publication, List<String> proofs,String email) throws Exception {
        String ref = success(portal("draft", null, Map.of("publicationId", publication, "email", email))).asText();
        success(portal("request", null, Map.of("reference", ref)));
        return success(portal("verify", null, Map.of("reference", ref, "proof", proofs.get(proofs.size()-1)))).asText();
    }

    @Test
    void versionedForms() throws Exception {
        exerciseDraftChange(false);
    }

    @Test
    void versionedSaveAndSubmissionCompete() throws Exception {
        exerciseDraftChange(true);
    }

    private void exerciseDraftChange(boolean concurrent) throws Exception {
        long pub = publishFixture();
        var proofs = collectProofs();
        var session = verifiedDraft(pub, proofs,"form-revision@example.invalid");
        var base = new HashMap<String,Object>(Map.of("publicationId",pub,"revision",0,
                "intentConfirmed",true,"answers",Map.of("name","First","EDUCATION","School")));
        success(portal("save",session,base)); // D1 was created before a definition existed.
        var approved = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        approved.setConfigActions(List.of("FORM_READ","FORM_EDIT","FORM_PUBLISH"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,401),(43001,402),(43001,403)");
        var query = Map.of("companyId",company,"kind","APPLICATION","code","SOCIAL");
        String route = "/application/forms/";
        denied(submit(ADMIN,route+"history",query));
        assertEquals(0, success(submit(MANAGER,route+"history",query)).size());
        var field = Map.of("key","TRACK","type","SINGLE","label",Map.of("zh_CN","方向","zh_TW","方向","en_US","Track"),
                "required",true,"options",List.of(Map.of("key","A","label",Map.of("zh_CN","甲","zh_TW","甲","en_US","A")),
                        Map.of("key","B","label",Map.of("zh_CN","乙","zh_TW","乙","en_US","B"))));
        var child = Map.of("key","DETAIL","type","SHORT","maxLength",30,"required",true,
                "label",Map.of("zh_CN","描述","zh_TW","描述","en_US","Detail"),"when",Map.of("key","TRACK","is","A"));
        var save = new HashMap<String,Object>(query);
        var notice = Map.of("zh_CN","请确认","zh_TW","請確認","en_US","Please confirm");
        save.put("requestId","d1");
        save.put("expectedRevision",0);
        save.put("definition",Map.of("fields",List.of(field,field),"notice",notice));
        assertNotEquals(0, submit(MANAGER,route+"save",save).path("code").asInt());
        save.put("definition",Map.of("fields",List.of(field,child),"notice",notice));
        denied(submit(ADMIN,route+"save",save));
        var draft = success(submit(MANAGER,route+"save",save));
        assertEquals(draft,success(submit(MANAGER,route+"save",save)));
        var publish = new HashMap<String,Object>(Map.of("companyId",company,"formRevisionId",draft.path("formRevisionId").asLong(),
                "expectedVersion",1,"requestId","p1"));
        denied(submit(ADMIN,route+"publish",publish));
        var published = success(submit(MANAGER,route+"publish",publish));
        assertEquals(published,success(submit(MANAGER,route+"publish",publish)));
        publish.put("expectedVersion",2);
        assertNotEquals(0,submit(MANAGER,route+"publish",publish).path("code").asInt());
        approved.setConfigActions(List.of("FORM_READ","FORM_EDIT"));
        publish.put("expectedVersion",1);
        denied(submit(MANAGER,route+"publish",publish));
        approved.setConfigActions(List.of("FORM_READ","FORM_EDIT","FORM_PUBLISH"));
        var upgraded = success(portal("intake",session,Map.of()));
        assertTrue(upgraded.path("formChanged").asBoolean());
        assertEquals("First",upgraded.path("answers").path("name").asText());
        long first = published.required("formRevisionId").asLong();
        base.put("revision",1);
        base.put("formRevisionId",first);
        base.put("noticeVersion",1);
        base.put("requestId","d1-update");
        base.put("formAnswers",Map.of("TRACK","A","DETAIL","old-private"));
        assertNotEquals(0,portal("save",session,base).path("code").asInt());
        base.put("confirmVersion",true);
        success(portal("save",session,base));
        assertEquals(2,success(portal("save",session,base)).required("revision").asInt());
        save.put("expectedRevision",1);
        save.put("requestId","d2");
        var revised = new HashMap<String,Object>(field);
        revised.put("options",List.of(Map.of("key","B","label",Map.of("zh_CN","乙","zh_TW","乙","en_US","B"))));
        save.put("definition",Map.of("fields",List.of(revised),"notice",notice));
        var next = success(submit(MANAGER,route+"save",save));
        publish.put("formRevisionId",next.required("formRevisionId").asLong());
        publish.put("requestId","p2");
        success(submit(MANAGER,route+"publish",publish));
        base.put("revision",2);
        base.put("requestId","submit-d1");
        assertNotEquals(0,portal("submit",session,base).path("code").asInt());
        var diff = success(portal("intake",session,Map.of()));
        assertTrue(diff.path("formChanged").asBoolean());
        assertEquals(0,diff.required("formAnswers").size());
        assertTrue(diff.required("previousAnswers").toString().contains("old-private"));
        base.put("formRevisionId",next.required("formRevisionId").asLong());
        base.put("noticeVersion",2);
        assertNotEquals(0,portal("submit",session,base).path("code").asInt());
        base.put("formAnswers",Map.of("TRACK","B","DETAIL","hidden"));
        assertNotEquals(0,portal("submit",session,base).path("code").asInt());
        assertEquals(0,count("SELECT count(*) FROM t_application"));
        base.put("formAnswers",Map.of("TRACK","B"));
        if (concurrent) {
            var concurrentDraft=new HashMap<>(base);
            concurrentDraft.put("requestId","save-on-change");
            var replies=concurrently(() -> portal("save",session,concurrentDraft),
                    () -> portal("submit",session,base));
            assertEquals(1,replies.stream().filter(r -> r.required("code").asInt()==0).count());
            assertEquals(1,count("SELECT count(*) FROM t_portal_intake WHERE revision=3"));
            if (replies.get(0).required("code").asInt()==0) {
                assertEquals(0,count("SELECT count(*) FROM t_application"));
                assertNotEquals(0,portal("submit",session,base).required("code").asInt());
                base.put("revision",3);
                base.put("requestId","submit-after-refresh");
            } else {
                assertEquals(1,count("SELECT count(*) FROM t_application"));
                assertNotEquals(0,portal("save",session,concurrentDraft).required("code").asInt());
            }
        }
        var receipt = success(portal("submit",session,base));
        assertEquals(receipt,success(portal("submit",session,base)));
        assertEquals("ACCEPTED",receipt.path("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_portal_intake WHERE form_answers->>'TRACK'='B' AND NOT jsonb_exists(form_answers,'DETAIL') AND prior_form_answers::text LIKE '%old-private%'"));
        assertEquals(1,count("SELECT count(*) FROM t_form_revision WHERE status='PUBLISHED'"));
        assertFalse(success(submit(MANAGER,route+"history",query)).toString().contains("old-private"));
        save.put("requestId","changed-type");
        save.put("expectedRevision",2);
        save.put("definition",Map.of("fields",List.of(Map.of("key","TRACK","type","DATE","required",false,
                "label",field.get("label"))),"notice",notice));
        assertNotEquals(0,submit(MANAGER,route+"save",save).path("code").asInt());
        save.put("requestId","restore-1");
        save.put("sourceRevisionId",first);
        save.put("definition",Map.of("fields",List.of(field,child),"notice",notice));
        var restore = success(submit(MANAGER,route+"save",save));
        assertEquals(3,restore.required("revision").asInt());
        publish.put("formRevisionId",restore.required("formRevisionId").asLong());
        publish.put("requestId","p3");
        success(submit(MANAGER,route+"publish",publish));
        assertEquals(1,count("SELECT count(*) FROM t_portal_intake i JOIN t_form_revision f USING(company_id,form_revision_id) WHERE f.revision=2 AND f.status='RETIRED'"));
        assertEquals(1,count("SELECT count(*) FROM t_form_revision WHERE revision=3 AND source_revision_id="+first));
    }

    private Map<String,Object> guestStart(long publication,String email) {
        return new HashMap<>(Map.of("publicationId",publication,"email",email,
                "requestId",java.util.UUID.randomUUID().toString(),
                "credential",java.util.UUID.randomUUID().toString().replace("-","").repeat(2)));
    }

    private String openGuest(Map<String,Object> command) throws Exception {
        return success(portal("guest/start",null,command)).required("session").asText();
    }

    @Test
    void guestDraftIsolation() throws Exception {
        long pub=publishFixture();
        var first=guestStart(pub,"shared-guest@example.invalid");
        var second=guestStart(pub,"shared-guest@example.invalid");
        int accountsBefore=count("SELECT count(*) FROM t_portal_account");
        String old=openGuest(first), a=openGuest(first), b=openGuest(second);
        assertEquals(2,count("SELECT count(*) FROM t_guest_access"));
        assertEquals(accountsBefore,count("SELECT count(*) FROM t_portal_account"));
        assertEquals(0,count("SELECT count(*) FROM t_portal_account WHERE email='shared-guest@example.invalid'"));
        assertEquals(0,count("SELECT count(*) FROM t_portal_access WHERE verified_at IS NOT NULL OR session_hash IS NOT NULL"));
        assertNotEquals(0,portal("intake",old,Map.of()).get("code").asInt());
        var credential=Map.of("credential",first.get("credential"));
        var data=new HashMap<String,Object>(Map.of("name","First","EDUCATION","School"));
        var form=new HashMap<String,Object>(Map.of("requestId","save-1","publicationId",pub,"revision",0,"answers",data));
        var asset=success(portal("upload",a,Map.of("name","guest.pdf","pdf",syntheticPdf()))).get("assetId").asText();
        data.put("assetId",asset);
        assertNotEquals(0,portal("save",b,form).get("code").asInt());
        success(portal("save",a,form));
        success(portal("save",a,form));
        var noChange=new HashMap<>(form);
        noChange.put("requestId","unchanged");
        noChange.put("revision",1);
        assertEquals(1,success(portal("save",a,noChange)).get("revision").asLong());
        assertEquals(0,success(portal("intake",b,Map.of())).get("revision").asLong());
        success(portal("guest/exit",a,Map.of()));
        assertNotEquals(0,portal("intake",a,Map.of()).get("code").asInt());
        String fresh=success(portal("guest/resume",null,credential)).get("session").asText();
        assertEquals("First",success(portal("intake",fresh,Map.of())).get("answers").get("name").asText());
        db.update("UPDATE t_resume_asset SET expires_at=now()-interval '1 day' WHERE asset_id=?",asset);
        var expired=success(portal("intake",fresh,Map.of()));
        assertFalse(expired.hasNonNull("filename"));
        form.put("revision",1);
        form.put("intentConfirmed",true);
        form.put("requestId","send-1");
        assertNotEquals(0,portal("submit",fresh,form).get("code").asInt());
        data.remove("assetId");
        var pair=concurrently(()->portal("submit",fresh,form),()->portal("submit",fresh,form));
        var receipt=success(pair.get(0));
        assertEquals(receipt,success(pair.get(1)));
        assertEquals("ACCEPTED",receipt.get("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_application"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE resume_text IS NULL AND asset_id IS NULL"));
        assertEquals(1,count("SELECT count(*) FROM t_stage_visit"));
        assertFalse(receipt.toString().contains("First"));
        assertEquals(receipt,success(portal("guest/receipt",fresh,Map.of())));
        for (String path:List.of("guest/discard","profile","save","supplement","upload")) {
            Map<String,?> body=switch (path) {
                case "save" -> form;
                case "upload" -> Map.of("name","other.pdf","pdf",syntheticPdf());
                case "supplement" -> Map.of("requestId",java.util.UUID.randomUUID(),"resumeText","another");
                default -> Map.of();
            };
            assertNotEquals(0,portal(path,fresh,body).get("code").asInt(),path);
        }
        String after=success(portal("guest/resume",null,credential)).get("session").asText();
        assertEquals(receipt,success(portal("intake",after,Map.of())));
        data.put("name","different");
        assertNotEquals(0,portal("submit",after,form).get("code").asInt());
        success(portal("guest/discard",b,Map.of()));
        assertNotEquals(0,portal("guest/resume",null,Map.of("credential",second.get("credential"))).get("code").asInt());
    }

    @Test
    void guestDuplicateAndExpiryDoNotDiscloseOtherApplications() throws Exception {
        long pub=publishFixture();
        db.update("UPDATE t_opening_publication SET content=jsonb_set(content,'{category}','\"HOURLY\"')");
        var first=guestStart(pub,"hourly@example.invalid");
        var second=guestStart(pub,"hourly@example.invalid");
        String session=openGuest(first);
        var answers=Map.of("name","Sample","EDUCATION","Skills");
        var payload=Map.of("publicationId",pub,"revision",0,"requestId","first","answers",answers,"intentConfirmed",true);
        var saved=success(portal("submit",session,payload));
        String fresh=openGuest(second);
        var next=success(portal("submit",fresh,payload));
        assertNotEquals(saved.get("receipt"),next.get("receipt"));
        assertEquals("RECEIVED",next.get("status").asText());
        assertFalse(next.toString().contains("REVIEW"));
        assertEquals(1,count("SELECT count(*) FROM t_application"));
        assertEquals(1,count("SELECT count(*) FROM t_portal_intake WHERE status='REVIEW'"));
        db.execute("UPDATE t_guest_access SET session_until=now()-interval '1 minute'");
        assertNotEquals(0,portal("guest/receipt",fresh,Map.of()).get("code").asInt());
        var access=success(portal("guest/resume",null,Map.of("credential",second.get("credential"))));
        assertEquals(next,success(portal("guest/receipt",access.get("session").asText(),Map.of())));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"STOP,true","STOP,false","WITHDRAW,true","WITHDRAW,false","FORM,true","FORM,false"})
    void guestPublicationRace(String change, boolean submitFirst) throws Exception {
        long pub=publishFixture();
        var session=openGuest(guestStart(pub,"race-"+change+"-"+submitFirst+"@example.invalid"));
        var jdbc=new org.springframework.jdbc.core.JdbcTemplate(bean(javax.sql.DataSource.class));
        java.util.concurrent.Callable<JsonNode> mutate=()->{
            if ("STOP".equals(change)) {
                assertEquals(1,jdbc.update("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=?",opening));
            } else if ("WITHDRAW".equals(change)) {
                assertEquals(1,jdbc.update("UPDATE t_opening_publication SET withdrawn_at=now(),withdrawn_by=? WHERE publication_id=?",HR,pub));
            } else {
                long revision=jdbc.queryForObject("""
                    INSERT INTO t_form_revision(company_id,kind,code,revision,version,status,definition,created_by,
                      created_assignment_id,save_request,save_digest,published_by,published_assignment_id,published_at,
                      publish_request,publish_digest)
                    SELECT company_id,'APPLICATION','SOCIAL',1,2,'PUBLISHED','{"fields":[]}',employee_id,
                      assignment_id,'race-save',repeat('a',64),employee_id,assignment_id,now(),'race-publish',repeat('b',64)
                    FROM t_recruiting_assignment WHERE company_id=? AND role_code='R02' LIMIT 1 RETURNING form_revision_id
                    """,Long.class,company);
                assertEquals(1,jdbc.update("UPDATE t_opening_publication SET form_revision_id=? WHERE publication_id=?",revision,pub));
            }
            return json.createObjectNode().put("code",0).put("ok",true).put("data",true);
        };
        java.util.concurrent.Callable<JsonNode> send=()->portal("submit",session,Map.of("publicationId",pub,
            "revision",0,"requestId","guest-race","intentConfirmed",true,"answers",Map.of("name","Demo","EDUCATION","Skills")));
        var results=submitFirst ? orderedWrites(send,mutate) : orderedWrites(mutate,send);
        if (submitFirst) {
            success(results.get(1));
            assertEquals(success(results.get(0)),success(portal("guest/receipt",session,Map.of())));
        } else assertNotEquals(0,results.get(1).path("code").asInt());
        assertEquals(submitFirst ? 1 : 0,count("SELECT count(*) FROM t_application"));
        assertEquals(submitFirst ? 1 : 0,count("SELECT count(*) FROM t_portal_intake WHERE submitted_at IS NOT NULL AND form_revision_id IS NULL"));
    }

    @Test
    void guestExpiryClosedAndConflict() throws Exception {
        long pub=publishFixture();
        var start=guestStart(pub,"inactive@example.invalid");
        var session=openGuest(start);
        var form=Map.of("requestId","a","publicationId",pub,"revision",0,"answers",Map.of("name","Stored"));
        success(portal("save",session,form));
        assertNotEquals(0,portal("save",session,Map.of("requestId","b","publicationId",pub,
                "revision",0,"answers",Map.of("name","Conflict"))).get("code").asInt());
        db.update("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=?",opening);
        var state=success(portal("intake",session,Map.of()));
        assertEquals("CLOSED",state.get("status").asText());
        assertEquals("Stored",state.get("answers").get("name").asText());
        assertNotEquals(0,portal("save",session,form).get("code").asInt());
        db.execute("UPDATE t_guest_access SET valid_until=now()-interval '1 minute'");
        assertNotEquals(0,portal("intake",session,Map.of()).get("code").asInt());
        assertNotEquals(0,portal("guest/resume",null,Map.of("credential",start.get("credential"))).get("code").asInt());
        assertEquals(0,count("SELECT count(*) FROM t_application"));
    }

    @Test
    void portalIntake() throws Exception {
        long pub = publishFixture();
        var proofs = collectProofs();
        String a = verifiedDraft(pub, proofs);
        String b = verifiedDraft(pub, proofs);
        assertNotEquals(0, portal("intake", null, Map.of()).required("code").asInt());
        String asset = success(portal("upload", a, Map.of("name","cv.pdf","pdf",syntheticPdf()))).required("assetId").asText();
        var answers = new HashMap<String,String>(Map.of("name","First","assetId",asset));
        var form = new HashMap<String,Object>(Map.of("publicationId",pub,"revision",0,"intentConfirmed",true,"answers",answers));
        assertNotEquals(0, portal("save", b, form).required("code").asInt());
        success(portal("save", a, form));
        assertNotEquals(0, portal("save", a, form).required("code").asInt());
        assertEquals("First", success(portal("intake", a, Map.of())).path("answers").path("name").asText());
        assertEquals(0, success(portal("intake", b, Map.of())).required("revision").asInt());
        form.put("revision",1);
        assertNotEquals(0, portal("submit", a, form).required("code").asInt());
        answers.put("EDUCATION","School");
        db.update("UPDATE t_resume_asset SET expires_at=now()-interval '1 minute' WHERE asset_id=?",asset);
        assertNotEquals(0, portal("submit", a, form).required("code").asInt());
        answers.remove("assetId");
        db.update("UPDATE t_opening_publication SET content=jsonb_set(content,'{resumeOptional}','false')");
        assertNotEquals(0, portal("submit", a, form).required("code").asInt());
        db.update("UPDATE t_opening_publication SET content=jsonb_set(content,'{resumeOptional}','true')");
        // Fail after candidate creation, then retry the same revision concurrently.
        db.execute("ALTER TABLE t_application ADD CONSTRAINT test_stop_intake CHECK (entry_mode <> 'CAREERS')");
        try {
            assertNotEquals(0, portal("submit", a, form).required("code").asInt());
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_candidate", Integer.class));
            assertEquals(0, db.queryForObject("SELECT count(*) FROM t_resume", Integer.class));
        } finally {
            db.execute("ALTER TABLE t_application DROP CONSTRAINT test_stop_intake");
        }
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        JsonNode result;
        try {
            var replies = pool.<JsonNode>invokeAll(List.of(() -> portal("submit", a, form), () -> portal("submit", a, form)));
            result = success(replies.get(0).get());
            assertEquals(result, success(replies.get(1).get()));
        } finally {
            pool.shutdownNow();
        }
        assertEquals("ACCEPTED",result.required("status").asText());
        assertEquals(result,success(portal("submit", a, form)));
        long id = success(portal("profile", a, Map.of())).required("applicationId").asLong();
        assertTrue(success(perform(HR,get("/application/detail/"+id))).required("formSnapshot").asText().contains("School"));
        answers.put("name","Second");
        assertNotEquals(0, portal("submit", a, form).required("code").asInt());
        form.put("revision",0);
        db.update("UPDATE t_opening_publication SET withdrawn_at=now(),withdrawn_by=?",HR);
        assertNotEquals(0, portal("submit", b, form).required("code").asInt());
        assertEquals(result,success(portal("intake", a, Map.of())));
        long newer = db.queryForObject("""
                INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content)
                SELECT company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content
                FROM t_opening_publication WHERE publication_id=? RETURNING publication_id
                """,Long.class,pub);
        assertNotEquals(0,portal("submit",b,form).required("code").asInt());
        form.put("publicationId",newer);
        assertNotEquals(0,portal("submit",b,form).required("code").asInt());
        form.put("confirmVersion",true);
        assertNotEquals(0, portal("submit", b, form).required("code").asInt());
        assertNotEquals(0, portal("upload", b, Map.of("name","new.pdf","pdf",syntheticPdf())).required("code").asInt());
        String fresh = verifiedDraft(newer, proofs);
        answers.put("assetId",success(portal("upload",fresh,Map.of("name","new.pdf","pdf",syntheticPdf()))).required("assetId").asText());
        assertEquals("REVIEW",success(portal("submit", fresh, form)).required("status").asText());
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_application WHERE entry_mode='CAREERS'",Integer.class));
        String queue = "/application/intakeQueue/"+opening;
        denied(submit(OTHER,queue,Map.of()));
        long access = success(submit(HR,queue,Map.of())).get(0).required("accessId").asLong();
        var decision = Map.of("openingId",opening,"accessId",access,"accept",true);
        denied(submit(OTHER,"/application/resolveIntake",decision));
        success(submit(HR,"/application/resolveIntake",decision));
        denied(submit(HR,"/application/resolveIntake",decision));
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_resume r JOIN t_resume_asset a USING(asset_id) WHERE a.expires_at='infinity'",Integer.class));
        assertEquals(2,db.queryForObject("SELECT count(*) FROM t_application WHERE received_by=? AND created_by IS NULL",Integer.class,HR));
    }

    @Test
    void accountIsolation() throws Exception {
        long pub = publishFixture();
        var proofs = collectProofs();
        var email = "web@example.invalid";
        var address = Map.of("email",email);
        String old = success(portal("draft",null,Map.of("publicationId",pub,"email",email))).asText();
        var brand=success(portal("account/site",null,Map.of()));
        assertFalse(brand.has("loginFailMaxTimes"));
        assertTrue(brand.has("headline"));
        success(portal("account/send",null,address));
        var mailProof = proofs.get(proofs.size()-1);
        assertNotEquals(0,portal("account/login",null,Map.of("email",email,"proof",mailProof)).required("code").asInt());
        var login = Map.of("email",email,"proof",mailProof,"personal","a".repeat(64),"enroll",true);
        String session = success(portal("account/login",null,login)).asText();
        assertNotEquals(0,portal("account/login",null,login).required("code").asInt());
        assertEquals(0,success(portal("account/mine",session,Map.of())).size());
        var child=success(portal("account/draft",session,Map.of("id",pub))).asText();
        success(portal("profile",child,Map.of()));
        assertNotEquals(0,portal("account/mine",child,Map.of()).required("code").asInt());
        var mine=success(portal("account/mine",session,Map.of()));
        assertEquals(1,mine.size());
        var item=Map.of("id",mine.get(0).required("accessId").asLong());
        success(portal("account/open",session,item));
        assertNotEquals(0,portal("account/open",null,item).required("code").asInt());
        String other="another@example.invalid";
        success(portal("account/send",null,Map.of("email",other)));
        String second=success(portal("account/login",null,Map.of("email",other,"proof",proofs.get(proofs.size()-1),"personal","b".repeat(64),"enroll",true))).asText();
        assertNotEquals(0,portal("account/open",second,item).required("code").asInt());
        success(portal("request",null,Map.of("reference",old)));
        var bind=Map.of("reference",old,"proof",proofs.get(proofs.size()-1));
        assertNotEquals(0,portal("account/bind",second,bind).required("code").asInt());
        success(portal("account/bind",session,bind));
        assertNotEquals(0,portal("account/bind",session,bind).required("code").asInt());
        assertEquals(2,success(portal("account/mine",session,Map.of())).size());
        success(portal("account/send",null,address));
        String sharedProof = proofs.get(proofs.size()-1);
        for (boolean enroll : List.of(true,false)) {
            assertNotEquals(0,portal("account/login",null,Map.of("email",email,"proof",sharedProof,
                    "personal","c".repeat(64),"enroll",enroll)).required("code").asInt());
        }
        assertEquals(2,success(portal("account/mine",session,Map.of())).size());
        success(portal("account/logout",session,Map.of()));
        var fresh = success(portal("account/login",null,Map.of("email",email,"proof",sharedProof,
                "personal","a".repeat(64)))).asText();
        assertEquals(2,success(portal("account/mine",fresh,Map.of())).size());
        assertNotEquals(0,portal("account/mine",session,Map.of()).required("code").asInt());
    }

    private List<String> collectProofs() {
        var proofs = new java.util.ArrayList<String>();
        var sender = bean(org.springframework.mail.javamail.JavaMailSender.class);
        org.mockito.Mockito.doAnswer(call -> {
            org.springframework.mail.SimpleMailMessage mail = call.getArgument(0);
            proofs.add(mail.getText().lines().skip(1).findFirst().orElseThrow());
            return null;
        }).when(sender).send(org.mockito.Mockito.any(org.springframework.mail.SimpleMailMessage.class));
        return proofs;
    }

    @Test
    void portalIsolation() throws Exception {
        var proofs = collectProofs();
        var sender = bean(org.springframework.mail.javamail.JavaMailSender.class);
        long first = add("portal-a");
        long second = add("portal-b");
        denied(submit(OTHER, "/application/portal/" + first, Map.of()));
        String a = success(submit(HR, "/application/portal/" + first, Map.of())).asText();
        String b = success(submit(HR, "/application/portal/" + second, Map.of())).asText();
        for (int i = 0; i < 2; i++)
            assertEquals(0, portal("review", null, Map.of("reference", a)).required("code").asInt());
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_portal_event WHERE action='REVIEW_REQUEST'", Integer.class));
        assertTrue(success(perform(HR, get("/application/detail/" + first))).required("portalReview").asBoolean());
        for (String ref : List.of(a, a, b))
            assertEquals(0, portal("request", null, Map.of("reference", ref)).path("code").asInt());
        for (String proof : List.of(proofs.get(0), proofs.get(2)))
            assertNotEquals(0, portal("verify", null, Map.of("reference", a, "proof", proof)).required("code").asInt());
        var credential = Map.of("reference", a, "proof", proofs.get(1));
        String session = success(portal("verify", null, credential)).asText();
        assertNotEquals(0, portal("verify", null, credential).required("code").asInt());
        String other = success(portal("verify", null, Map.of("reference", b, "proof", proofs.get(2)))).asText();
        success(advance(HR, move(first, "portal-progress")));
        var timeline = success(portal("profile", session, Map.of())).required("progress");
        assertEquals(2, timeline.size());
        assertEquals("面试", timeline.get(1).required("label").asText());
        assertEquals(2, timeline.get(1).size());
        var isolated = success(portal("profile", other, Map.of("applicationId", first)));
        assertEquals(second, isolated.required("applicationId").asLong());
        assertEquals(1, isolated.required("progress").size());
        var profile = success(portal("profile", session, Map.of()));
        assertEquals(first, profile.required("applicationId").asLong());
        assertEquals("INTERVIEW-1",profile.required("contactNoticeVersion").asText());
        var contact = Map.of("granted",true,"purpose","INTERVIEW_CONTACT","noticeVersion","INTERVIEW-1","expectedEvent",0);
        assertNotEquals(0,portal("consent",session,Map.of("granted",true,"purpose","INTERVIEW_CONTACT",
                "noticeVersion","TALENT-1","expectedEvent",0)).required("code").asInt());
        var grantedContact = success(portal("consent",session,contact));
        assertEquals(0,grantedContact.required("history").size());
        assertEquals(0,success(portal("profile",other,Map.of())).required("contactHistory").size());
        assertNotEquals(0,portal("consent",session,contact).required("code").asInt());
        long grantedId = grantedContact.required("contactHistory").get(0).required("eventId").asLong();
        var revokedContact = success(portal("consent",session,Map.of("granted",false,"purpose","INTERVIEW_CONTACT",
                "noticeVersion","INTERVIEW-1","expectedEvent",grantedId)));
        assertEquals("REVOKE",revokedContact.required("contactHistory").get(0).required("action").asText());
        success(portal("consent",session,Map.of("granted",true,"purpose","INTERVIEW_CONTACT","noticeVersion","INTERVIEW-1",
                "expectedEvent",revokedContact.required("contactHistory").get(0).required("eventId").asLong())));
        var supplement = Map.of("requestId", java.util.UUID.randomUUID().toString(), "resumeText", "New private evidence");
        assertNotEquals(0,portal("supplement",null,supplement).required("code").asInt());
        success(portal("supplement",session,supplement));
        success(portal("supplement",session,supplement));
        assertEquals("New private evidence", success(detail(HR,first)).required("resumeText").asText());
        assertEquals(TEXT, success(detail(HR,second)).required("resumeText").asText());
        assertNotEquals(0,portal("withdraw/1",session,Map.of()).required("code").asInt());
        for (int n=0;n<2;n++)
            assertEquals("WITHDRAWN",success(portal("withdraw/2",session,Map.of())).required("withdrawal").asText());
        assertEquals("SCREENING",success(detail(HR,second)).required("stage").asText());
        assertFalse(profile.has("resumeText"));
        assertNotEquals(0, portal("profile", a, Map.of()).required("code").asInt());
        var grant = Map.of("granted", true, "purpose", "TALENT", "noticeVersion", "TALENT-1", "expectedEvent", 0);
        long event = success(portal("consent", session, grant)).required("history").get(0).required("eventId").asLong();
        var revoke = Map.of("granted", false, "purpose", "TALENT", "noticeVersion", "TALENT-1", "expectedEvent", event);
        assertEquals(2, success(portal("consent", session, revoke)).required("history").size());
        assertNotEquals(0, portal("consent", session, grant).required("code").asInt());
        assertEquals(0, portal("change", session, Map.of("email", "new@example.invalid")).required("code").asInt());
        assertNotEquals(0, portal("confirm", session, Map.of("oldProof", proofs.get(4), "newProof", proofs.get(4))).required("code").asInt());
        String rotated = success(portal("confirm", session, Map.of("oldProof", proofs.get(3), "newProof", proofs.get(4)))).asText();
        assertNotEquals(a, rotated);
        assertNotEquals(0, portal("request", null, Map.of("reference", a)).required("code").asInt());
        assertEquals("REVOKE",db.queryForObject("""
                SELECT action FROM t_portal_event e JOIN t_portal_access p USING(company_id,access_id,application_id) WHERE e.application_id=?
                  AND purpose='INTERVIEW_CONTACT' ORDER BY event_id DESC LIMIT 1
                """,String.class,first));
        assertNotEquals(0, portal("profile", session, Map.of()).required("code").asInt());
        assertEquals(CONTACT, success(portal("profile", other, Map.of())).required("email").asText());
        assertEquals("new@example.invalid", success(perform(HR, get("/application/detail/" + first))).required("email").asText());
        assertEquals(0, portal("request", null, Map.of("reference", b)).required("code").asInt());
        db.update("UPDATE t_portal_access SET proof_until=now()-interval '1 minute' WHERE application_id=?", second);
        assertNotEquals(0, portal("verify", null, Map.of("reference", b, "proof", proofs.get(5))).required("code").asInt());
        assertNotEquals(0, perform(HR, post("/portal/profile")).required("code").asInt());
        var denied = mvc.perform(get("/application/detail/" + second).header("X-Portal-Session", other))
                .andReturn().getResponse();
        assertEquals(30007, json.readTree(denied.getContentAsByteArray()).required("code").asInt());
        db.update("UPDATE t_portal_access SET session_until=now()-interval '1 minute' WHERE application_id=?", second);
        assertNotEquals(0, portal("profile", other, Map.of()).required("code").asInt());
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("fixture"))
                .when(sender).send(org.mockito.Mockito.any(org.springframework.mail.SimpleMailMessage.class));
        assertNotEquals(0, portal("request", null, Map.of("reference", rotated)).required("code").asInt());
        assertEquals(1, db.queryForObject("SELECT count(*) FROM t_portal_event WHERE action='DELIVERY_FAILED'", Integer.class));
        org.mockito.Mockito.reset(sender);
    }

    private long add(String key) throws Exception {
        return success(register(HR, input(key))).required("applicationId").asLong();
    }

    @Test
    void markdownVersion() throws Exception {
        long first = success(register(HR, input("plain"))).required("applicationId").asLong();
        var next = input("formatted");
        next.put("bodyFormat", "MARKDOWN");
        next.put("resumeText", "## Experience");
        next.put("reuseApplicationId", first);
        long second = success(register(HR, next)).required("applicationId").asLong();
        assertEquals("PLAIN", success(detail(HR, first)).required("bodyFormat").asText());
        assertEquals("MARKDOWN", success(detail(HR, second)).required("bodyFormat").asText());
        next.put("bodyFormat", "PLAIN");
        assertNotEquals(0, register(HR, next).required("code").asInt());
    }

    private String syntheticPdf() throws Exception {
        var stream = new java.io.ByteArrayOutputStream();
        try (var pdf = new org.apache.pdfbox.pdmodel.PDDocument()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(stream);
        }
        return java.util.Base64.getEncoder().encodeToString(stream.toByteArray());
    }

    @Test
    void baselineCombinedMaterialKeepsPriorVersionAndReceipt() throws Exception {
        long prior = add("prior-text");
        String data = syntheticPdf();
        var file = success(submit(HR, "/application/upload",
                Map.of("name", "both.pdf", "openingId", opening, "pdf", data)));
        var form = input("baseline-both");
        form.put("reuseApplicationId", prior);
        form.put("bodyFormat", "MARKDOWN");
        form.put("resumeText", "## Experience");
        form.put("assetId", file.required("assetId").asText());
        var receipt = success(register(HR, form));
        assertEquals(receipt, success(register(HR, form)));
        long current = receipt.required("applicationId").asLong();
        var currentView = success(detail(HR, current));
        assertTrue(currentView.required("attached").asBoolean());
        assertEquals("MARKDOWN", currentView.required("bodyFormat").asText());
        assertEquals("## Experience", currentView.required("resumeText").asText());
        assertEquals(TEXT, success(detail(HR, prior)).required("resumeText").asText());
        assertEquals(data, success(perform(HR, get("/application/download/{id}", current))).asText());
        denied(perform(OTHER, get("/application/preview/{id}", current)));
        denied(perform(OTHER, get("/application/download/{id}", current)));
        assertEquals(1, count("SELECT count(*) FROM t_candidate"));
        assertEquals(2, count("SELECT count(*) FROM t_resume"));
        assertEquals(1, count("SELECT count(*) FROM t_resume WHERE resume_version=2 AND asset_id IS NOT NULL"));
    }

    @Test
    void privateOriginal() throws Exception {
        String data = syntheticPdf();
        var payload = Map.of("name", "example.pdf", "openingId", opening, "pdf", data);
        denied(submit(OTHER, "/application/upload", payload));
        assertNotEquals(0, submit(HR, "/application/upload", Map.of(
                "openingId", opening, "pdf", "YWJj", "name", "wrong.pdf")).required("code").asInt());
        var file = success(submit(HR, "/application/upload", payload));
        var form = input("original");
        form.remove("resumeText");
        form.put("assetId", file.required("assetId").asText());
        var receipt = success(register(HR, form));
        assertEquals(receipt, success(register(HR, form)));
        long id = receipt.required("applicationId").asLong();
        assertTrue(success(detail(HR, id)).required("attached").asBoolean());
        success(perform(HR, get("/application/preview/{id}", id)));
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        denied(perform(OTHER, get("/application/download/{id}", id)));
        db.update("DELETE FROM t_role_menu WHERE role_id=43004 AND menu_id=334");
        success(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
        db.update("INSERT INTO t_role_menu(role_id, menu_id) VALUES(43004,334)");
        db.update("DELETE FROM t_role_menu WHERE role_id=43004 AND menu_id=333");
        denied(perform(HR, get("/application/preview/{id}", id)));
        success(perform(HR, get("/application/download/{id}", id)));
        db.update("INSERT INTO t_role_menu(role_id, menu_id) VALUES(43004,333)");
        var expired = success(submit(HR, "/application/upload", payload));
        db.update("UPDATE t_resume_asset SET expires_at=now()-interval '1 minute'");
        var stale = input("stale-asset");
        stale.put("assetId", expired.required("assetId").asText());
        assertNotEquals(0, register(HR, stale).required("code").asInt());
        bean(org.openats.modules.candidate.service.ResumeExpiry.class).expire();
        assertEquals(1, count("SELECT count(*) FROM t_resume_asset"));
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        form.put("requestId", "again");
        assertNotEquals(0, register(HR, form).required("code").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE employee_id=?", HR);
        denied(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
    }

    private JsonNode detail(long actor, long application) throws Exception {
        return perform(actor, get("/application/detail/{id}", application));
    }

    private JsonNode page(long actor, long position) throws Exception {
        return submit(actor, "/application/resumes", Map.of("openingId", position, "pageNum", 1, "pageSize", 10));
    }

    private void noPrivateText(JsonNode response) {
        for (var field : List.of("email", "phone", "resumeText")) {
            assertFalse(response.hasNonNull(field), field);
        }
        assertFalse(response.toString().contains(CONTACT));
        assertFalse(response.toString().contains(PHONE));
        assertFalse(response.toString().contains("Private résumé"));
    }

    private void assertCounts(int people, int submissions) {
        assertEquals(people, count("SELECT count(*) FROM t_candidate"));
        assertEquals(submissions, count("SELECT count(*) FROM t_resume"));
        assertEquals(submissions, count("SELECT count(*) FROM t_application"));
        assertEquals(submissions, count("SELECT count(*) FROM t_stage_visit"));
        assertEquals(submissions, count("SELECT count(*) FROM t_application_receipt"));
        assertEquals(0, count("SELECT count(*) FROM t_application WHERE notify_flag"));
    }

    @Test
    void concurrentRegistration() throws Exception {
        var form = input("once");
        var replies = concurrently(() -> register(HR, form), () -> register(HR, form));
        var receipt = success(replies.get(0));
        assertEquals(receipt, success(replies.get(1)));
        assertEquals(receipt, success(register(HR, form)));
        assertEquals("SCREENING", receipt.required("stage").asText());
        noPrivateText(receipt);
        form.put("resumeText", "different");
        assertNotEquals(0, register(HR, form).required("code").asInt());
        assertCounts(1, 1);
        assertEquals(TEXT, db.queryForObject("SELECT resume_text FROM t_resume", String.class));
    }

    @Test
    void invalidInputLeavesNothing() throws Exception {
        for (var change : List.of(Map.entry("stage", "HIRED"), Map.entry("candidateId", 1),
                Map.entry("resumeId", 1), Map.entry("intentConfirmed", false), Map.entry("evidenceRef", ""),
                Map.entry("appliedAt", "2025-01-02T12:00:00Z"), Map.entry("appliedDate", "2999-01-01"),
                Map.entry("precision", "INSTANT"))) {
            var invalid = input("bad-" + change.getKey());
            invalid.put(change.getKey(), change.getValue());
            assertNotEquals(0, register(HR, invalid).required("code").asInt(), change.getKey());
        }
        var invalid = input("no-contact");
        invalid.remove("phone");
        invalid.remove("email");
        assertNotEquals(0, register(HR, invalid).required("code").asInt());
        denied(register(ADMIN, input("denied")));
        assertCounts(0, 0);
    }

    @Test
    void reuseAndIndependentSubmissions() throws Exception {
        long first = add("first");
        var second = input("new-version");
        second.put("reuseApplicationId", first);
        second.put("resumeText", "New material");
        second.put("sourceCode", "EVENT");
        second.put("email", "new@example.invalid");
        long next = success(register(HR, second)).required("applicationId").asLong();
        assertNotEquals(first, next);
        var original = success(detail(HR, first));
        assertEquals(TEXT, original.required("resumeText").asText());
        assertEquals(CONTACT, original.required("email").asText());
        assertEquals(PHONE, original.required("phone").asText());
        assertEquals(1, original.required("resumeVersion").asInt());
        var later = success(detail(HR, next));
        assertEquals("New material", later.required("resumeText").asText());
        assertEquals(2, later.required("resumeVersion").asInt());
        assertEquals("EVENT", later.required("sourceCode").asText());
        assertCounts(1, 2);
        var mismatch = input("different-person");
        mismatch.put("reuseApplicationId", first);
        mismatch.put("name", "Someone Else");
        assertNotEquals(0, register(HR, mismatch).required("code").asInt());
        add("same-contact-new-intent");
        assertCounts(2, 3);
    }


    @Test
    void oneCandidateTwoOpenings() throws Exception {
        assign(OTHER, FULL, true);
        long otherOpening = create(OTHER).required("openingId").asLong();
        long first = add("first");
        var reuse = input("reuse");
        reuse.put("reuseApplicationId", first);
        reuse.put("resumeText", "Other job only");
        long second = success(register(HR, reuse)).required("applicationId").asLong();
        // Model historical data in the isolated fixture. The API permits only same-opening reuse.
        assertEquals(1, db.update("UPDATE t_application SET opening_id=? WHERE application_id=?", otherOpening, second));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43004,315)");
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN"),false);
        var period=Map.of("company",company,"openings",List.of(opening,otherOpening),"start","2025-01-01","end","2025-01-31");
        denied(submit(HR,"/application/report/query",period));
        var totals=success(submit(BACKUP,"/application/report/query",period)).required("result");
        assertEquals(1,totals.get("people").asInt());
        assertEquals(2,totals.get("applications").asInt());
        denied(detail(HR, second));
        denied(detail(OTHER, first));
        denied(page(HR, otherOpening));
        denied(page(OTHER, opening));
        assertEquals(TEXT, success(detail(HR, first)).required("resumeText").asText());
        assertEquals("Other job only", success(detail(OTHER, second)).required("resumeText").asText());
        for (long actor : List.of(HR, OTHER)) {
            var visible = success(page(actor, actor == HR ? opening : otherOpening));
            assertEquals(1, visible.required("total").asInt());
            assertEquals(1, visible.required("list").size());
            var summary = visible.required("list").get(0);
            assertEquals(actor == HR ? first : second, summary.required("applicationId").asLong());
            noPrivateText(summary);
        }
        reuse.put("requestId", "cross");
        reuse.put("openingId", otherOpening);
        denied(register(OTHER, reuse));
        assertCounts(1, 2);
        denied(advance(HR, move(second, "other-opening")));
        success(advance(HR, move(first, "first-opening")));
        assertEquals("SCREENING", success(detail(OTHER, second)).required("stage").asText());
    }

    @Test
    void confidentialOriginalScope() throws Exception {
        String data = syntheticPdf();
        var file = success(submit(HR, "/application/upload",
                Map.of("name", "restricted.pdf", "openingId", opening, "pdf", data)));
        var form = input("private-file");
        form.put("assetId", file.required("assetId").asText());
        long id = success(register(HR, form)).required("applicationId").asLong();
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        // Preview returns extracted text (the fixture has one blank page), never the PDF bytes.
        assertEquals(file.required("text").asText(), success(perform(HR, get("/application/preview/{id}", id))).asText());
        assertEquals(data, success(perform(HR, get("/application/download/{id}", id))).asText());
        var reduced = FULL.stream().filter(a -> !a.equals("OPENING_CONFIDENTIAL_READ")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), firstAssignment.required("assignmentId").asLong());
        denied(perform(HR, get("/application/preview/{id}", id)));
        denied(perform(HR, get("/application/download/{id}", id)));
        denied(detail(HR, id));
        denied(register(HR, form));
    }

    @Test
    void intakeReplay() throws Exception {
        db.update("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=?", opening);
        var original = input("previous");
        assertNotEquals(0, register(HR, original).required("code").asInt());
        success(submit(HR, "/opening/resumeIntake", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Allow", "requestId", "allow")));
        var receipt = success(register(HR, original));
        var reader = assign(OTHER, FULL, true);
        long id = receipt.required("applicationId").asLong();
        allowReading(id, reader);
        success(detail(OTHER, id));
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 2,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        denied(detail(OTHER, id));
        denied(board(OTHER, "SCREENING", 1));
        success(submit(HR, "/opening/stopIntake", Map.of("openingId", opening, "expectedVersion", 3,
                "reason", "Pause", "requestId", "pause")));
        assertEquals(receipt, success(register(HR, original)));
        assertNotEquals(0, register(HR, input("new")).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_application"));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "revoke-original")));
        denied(register(HR, original));
    }

    @Test
    void handoffRechecksReadAndReplay() throws Exception {
        var next = assign(OTHER, List.of("OPENING_READ", "APPLICATION_REGISTER", "APPLICATION_READ", "RESUME_READ"), false);
        assign(BACKUP, List.of("OPENING_READ", "OPENING_REASSIGN"), false);
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43004,315),(43004,316)");
        var period=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2099-01-01");
        var form = input("before");
        long id = success(register(HR, form)).required("applicationId").asLong();
        success(submit(BACKUP, "/opening/reassign", Map.of("openingId", opening, "ownerEmployeeId", OTHER,
                "previousAssignmentId", firstAssignment.required("assignmentId").asLong(),
                "expectedVersion", firstOpening.required("version").asLong(), "reason", "Transfer", "requestId", "transfer")));
        denied(detail(HR, id));
        denied(page(HR, opening));
        denied(register(HR, form));
        denied(submit(HR,"/application/report/query",period));
        denied(submit(HR,"/application/report/detail",period));
        var after=input("post-handoff");
        success(register(OTHER,after));
        var workload=success(submit(OTHER,"/application/report/query",period)).required("result").required("workload");
        assertEquals(2,workload.size());
        for(var person:workload) {
            assertEquals(1,person.get("handled").asInt());
            assertEquals(person.get("employee").asLong()==OTHER ? 2 : 0,person.get("pending").asInt());
        }
        var redacted = success(detail(OTHER, id));
        assertEquals(id, redacted.required("applicationId").asLong());
        noPrivateText(redacted);
        assertFalse(success(board(OTHER, "SCREENING", 1)).required("list").get(0).required("canAdvance").asBoolean());
        denied(advance(OTHER, move(id, "without-advance")));
        var reuse = input("without-reuse");
        reuse.put("reuseApplicationId", id);
        denied(register(OTHER, reuse));
        success(send(MANAGER, "revoke", revoke(next, "revoke-user")));
        denied(detail(OTHER, id));
        denied(register(OTHER, input("revoked")));
        denied(submit(OTHER,"/application/report/query",period));
        assertCounts(2, 2);
    }

    @Test
    void sourceAndDatePrecision() throws Exception {
        long id = add("date-only");
        var data = success(detail(HR, id));
        assertEquals("2025-01-02", data.required("appliedDate").asText());
        assertEquals("DATE", data.required("precision").asText());
        assertFalse(data.hasNonNull("appliedAt"));
        assertTrue(data.hasNonNull("acceptedAt"));
        assertTrue(data.hasNonNull("createdAt"));
        assertEquals("HR_MANUAL", data.required("entryMode").asText());
        assertEquals("员工推荐", data.required("sourceName").asText());
        try {
            assertEquals(1, db.update("UPDATE t_application_source SET source_name=? WHERE source_code='REFERRAL'", "Fixture"));
            assertEquals("员工推荐", success(detail(HR, id)).required("sourceName").asText());
        } finally {
            db.update("UPDATE t_application_source SET source_name=? WHERE source_code='REFERRAL'", "员工推荐");
        }
        var instant = input("instant");
        instant.put("precision", "INSTANT");
        instant.put("appliedAt", "2025-01-01T16:45:00Z");
        instant.put("sourceCode", "UNKNOWN");
        var info = success(detail(HR, success(register(HR, instant)).required("applicationId").asLong()));
        assertEquals("未知", info.required("sourceName").asText());
        assertTrue(info.hasNonNull("appliedAt"));
        instant.put("requestId", "wrong-day");
        instant.put("appliedDate", "2025-01-01");
        assertNotEquals(0, register(HR, instant).required("code").asInt());
        assertCounts(2, 2);
    }

    @Test
    void stageFailureRollsBack() throws Exception {
        var form = input("retry");
        db.execute("ALTER TABLE t_stage_visit ADD CONSTRAINT fixture_stage CHECK (stage <> 'SCREENING')");
        try {
            assertNotEquals(0, register(HR, form).required("code").asInt());
            assertCounts(0, 0);
        } finally {
            db.execute("ALTER TABLE t_stage_visit DROP CONSTRAINT fixture_stage");
        }
        success(register(HR, form));
        assertCounts(1, 1);
    }

    private JsonNode board(long actor, String stage, int number) throws Exception {
        return submit(actor, "/application/queryPage",
                Map.of("openingId", opening, "stage", stage, "flowVersion", 1, "pageNum", number, "pageSize", 1));
    }

    private Map<String, Object> move(long id, String key) {
        long firstVisit = db.queryForObject("""
                SELECT visit_id FROM t_stage_visit WHERE application_id=? AND previous_stage IS NULL AND flow_version=1
                """,Long.class,id);
        return new HashMap<>(Map.of("applicationId", id, "targetStage", "INTERVIEW",
                "flowVersion", 1, "visitId", firstVisit,
                "expectedVersion", 1, "requestId", key, "reason", "Ready for interview"));
    }

    @Test
    void report() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) SELECT 43004,n FROM generate_series(315,317) n");
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN"),false);
        String root="/application/report/";
        var q=Map.of("company",company,"department",WEST,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        assertEquals(1,success(submit(HR,root+"filters",Map.of())).required("jobs").size());
        denied(submit(OTHER,root+"query",q));
        var empty=success(submit(HR,root+"publish",q));
        assertFalse(empty.required("result").hasNonNull("interviewRate"));
        long last=0;
        for(int n=0;n<10;n++) {
            last=add("stats-"+n);
            if(n<4) success(advance(HR,move(last,"progress-"+n)));
        }
        // Keep the terminal fact and its final visit in one transaction (051).
        db.update("""
            WITH ended AS (
                UPDATE t_application SET stage='ELIMINATED',terminal_at='2025-01-06 00:00+08',
                    terminal_recorded_at='2025-01-06 00:00+08',terminal_reason_code='TEST'
                WHERE application_id=? RETURNING application_id
            )
            UPDATE t_stage_visit SET entered_at='2025-01-02 00:00+08',exited_at='2025-01-06 00:00+08'
            WHERE application_id IN (SELECT application_id FROM ended)
            """,last);
        db.update("""
            INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,created_assignment_id,
                started_at,ended_at,reason_code,resume_condition,review_date,handler_assignment_id,
                end_kind,end_evidence_ref,ended_by,ended_assignment_id,end_recorded_at)
            SELECT v.company_id,v.application_id,v.visit_id,a.created_by,a.assignment_id,
                '2025-01-03 00:00+08'::timestamptz + n*interval '6 hours',
                '2025-01-03 18:00+08'::timestamptz + n*interval '6 hours',
                'TEST','resume',current_date,a.assignment_id,'RESUME','proof',a.created_by,a.assignment_id,now()
            FROM t_stage_visit v JOIN t_application a USING(application_id) CROSS JOIN generate_series(0,1) n
            WHERE v.application_id=?""",last);
        db.update("UPDATE t_stage_visit SET exited_at='2025-01-04 00:00+08' WHERE application_id=?",last);
        db.update("""
            INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,exited_at,entered_by,flow_version)
            SELECT company_id,application_id,stage,'2025-01-04 00:00+08','2025-01-06 00:00+08',entered_by,flow_version
            FROM t_stage_visit WHERE application_id=?""",last);
        var result=success(submit(HR,root+"publish",q));
        var stats=result.required("result");
        assertEquals(10,stats.required("applications").asInt());
        assertEquals(40,stats.required("interviewRate").asInt());
        assertEquals(2,result.required("history").size());
        assertEquals(0,result.get("history").get(1).get("result").get("applications").asInt());
        var detail=success(submit(HR,root+"detail",q));
        var visits=detail.required("lines").get(9).required("visits");
        assertEquals(2,visits.size());
        var stage=stats.get("stages").get(0);
        assertEquals(10,stage.get("applications").asInt());
        assertEquals(11,stage.get("visits").asInt());
        assertEquals(345600,stage.required("seconds").asLong());
        assertEquals(259200,stage.required("net").asLong());
        var manager=success(submit(BACKUP,root+"query",q));
        assertFalse(manager.required("detail").asBoolean());
        assertFalse(manager.toString().contains(CONTACT));
        denied(submit(BACKUP,root+"detail",q));
        db.update("DELETE FROM t_role_menu WHERE role_id=43004 AND menu_id=316");
        denied(submit(HR,root+"detail",q));
        success(submit(HR,root+"query",q));
    }

    @Test
    void referral() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) SELECT 43004,n FROM generate_series(305,308) n");
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (43004,41002)");
        assign(OTHER,FULL,true);
        long pub=publishFixture();
        String root="/application/referral/";
        var lead=Map.of("publication",pub,"request",java.util.UUID.randomUUID().toString(),"name","Example","email",CONTACT);
        assertEquals(1,success(submit(BACKUP,root+"home",Map.of())).required("jobs").size());
        db.update("UPDATE t_opening SET confidential=true WHERE opening_id=?",opening);
        assertEquals(0,success(submit(BACKUP,root+"home",Map.of())).required("jobs").size());
        assertNotEquals(0,submit(BACKUP,root+"submit",lead).required("code").asInt());
        db.update("UPDATE t_opening SET confidential=false WHERE opening_id=?",opening);
        var pair=concurrently(() -> submit(BACKUP,root+"submit",lead), () -> submit(MANAGER,root+"submit",lead));
        long first=success(pair.get(0)).asLong();
        long second=success(pair.get(1)).asLong();
        assertEquals(first,success(submit(BACKUP,root+"submit",lead)).asLong());
        assertCounts(0,0);
        assertEquals(0,success(submit(BACKUP,root+"queue",Map.of())).size());
        var form=Map.of("id",first,"accepted",true,"resume",TEXT,"evidence","本人确认");
        denied(submit(BACKUP,root+"verify",form));
        success(submit(HR,root+"verify",form));
        long app=db.queryForObject("SELECT application_id FROM t_referral WHERE referral_id=?",Long.class,first);
        success(submit(HR,root+"verify",Map.of("id",second,"accepted",true,"application",app,"evidence","核实同次")));
        assertCounts(1,1);
        var queue=success(submit(OTHER,root+"queue",Map.of()));
        assertTrue(queue.get(0).required("row").required("disputed").asBoolean());
        assertTrue(queue.get(0).required("row").required("protectedNow").asBoolean());
        assertNotEquals(0,submit(OTHER,root+"reward",Map.of("id",first,"version",2,"action","ELIGIBLE",
                "amount",100,"currency","CNY","receipt","blocked")).required("code").asInt());
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43004,315)");
        var query=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2099-01-01");
        var report="/application/report/query";
        var frozen=success(submit(HR,report,query)).required("result");
        assertEquals(1,frozen.required("disputed").asInt());
        assertEquals(0,frozen.required("referred").asInt());
        var ruling=Map.of("id",first,"version",2,"reason","核实首份推荐");
        denied(submit(HR,root+"decide",ruling));
        success(submit(OTHER,root+"decide",ruling));
        var finalStats=success(submit(HR,report,query)).required("result");
        assertEquals(0,finalStats.required("disputed").asInt());
        assertEquals(1,finalStats.required("referred").asInt());
        assertNotEquals(0,submit(OTHER,root+"decide",ruling).required("code").asInt());
        assertEquals(2,count("SELECT count(*) FROM t_referral WHERE protected_until=(SELECT min(verified_at) FROM t_referral)+interval '90 days'"));
        db.update("UPDATE t_referral SET protected_until=now()");
        assertFalse(success(submit(OTHER,root+"queue",Map.of())).get(0).required("row").required("protectedNow").asBoolean());
        var later = new HashMap<String,Object>(lead);
        later.put("request",java.util.UUID.randomUUID().toString());
        long third = success(submit(MANAGER,root+"submit",later)).asLong();
        success(submit(HR,root+"verify",Map.of("id",third,"accepted",true,"application",app,"evidence","截止后核实")));
        assertEquals("EXISTING",db.queryForObject("SELECT status FROM t_referral WHERE referral_id=?",String.class,third));
        later.put("request",java.util.UUID.randomUUID().toString());
        long rejected = success(submit(MANAGER,root+"submit",later)).asLong();
        success(submit(HR,root+"verify",Map.of("id",rejected,"accepted",false,"evidence","拒绝")));
        later.put("request",java.util.UUID.randomUUID().toString());
        long stale = success(submit(MANAGER,root+"submit",later)).asLong();
        var mine=success(submit(BACKUP,root+"home",Map.of())).required("mine");
        assertEquals(1,mine.size());
        assertFalse(mine.toString().contains(CONTACT));
        db.update("UPDATE t_opening_publication SET withdrawn_at=now(),withdrawn_by=?",HR);
        assertNotEquals(0,submit(BACKUP,root+"submit",lead).required("code").asInt());
        assertNotEquals(0,submit(HR,root+"verify",Map.of("id",stale,"accepted",true,"evidence","expired","resume",TEXT)).required("code").asInt());
        assertCounts(1,1);
    }

    private long publishFixture() {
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
        return pub;
    }

    @Test
    void talent() throws Exception {
        assign(OTHER,FULL,true);
        String root="/application/talent/";
        var target=success(submit(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,
                "title","Data","location","West","ownerEmployeeId",HR,"seatCount",1,"requestId","talent-target")));
        long job=target.required("openingId").asLong();
        String pdf=syntheticPdf();
        var form=input("talent");
        form.put("assetId",success(submit(HR,"/application/upload",Map.of("name","file.pdf","openingId",opening,
                "pdf",pdf))).required("assetId").asText());
        long id=success(register(HR,form)).required("applicationId").asLong();
        String ref=success(submit(HR,"/application/portal/"+id,Map.of())).asText();
        var proofs=collectProofs();
        success(portal("request",null,Map.of("reference",ref)));
        String session=success(portal("verify",null,Map.of("reference",ref,"proof",proofs.get(0)))).asText();
        var labels=Map.of("id",id,"category","技术","tags",List.of("数据","数据"));
        denied(submit(HR,root+"add",labels));
        long event=success(portal("consent",session,Map.of("granted",true,"purpose","TALENT","noticeVersion","TALENT-1",
                "expectedEvent",0))).required("history").get(0).required("eventId").asLong();
        denied(submit(OTHER,root+"add",labels));
        success(submit(HR,root+"add",labels));
        assertNotEquals(0,submit(HR,root+"add",labels).required("code").asInt());
        var query=Map.of("company",company);
        var card=success(submit(HR,root+"list",query)).get(0);
        assertEquals(1,card.required("tags").size());
        long member=card.required("id").asLong();
        var key=Map.of("id",member);
        success(submit(HR,root+"classify",Map.of("id",member,"category","技术","tags",List.of("研发"))));
        assertEquals(0,success(submit(OTHER,root+"list",query)).size());
        denied(submit(OTHER,root+"detail",key));
        String until=java.time.Instant.now().plusSeconds(7200).toString();
        var share=new HashMap<String,Object>(Map.of("id",member,"employee",OTHER,"until",until,"download",false));
        success(submit(HR,root+"share",share));
        assertEquals(1,success(submit(HR,root+"detail",key)).required("shares").size());
        var shared=success(submit(OTHER,root+"detail",key));
        assertEquals(TEXT,shared.required("text").asText());
        assertFalse(shared.toString().contains("研发"));
        denied(submit(OTHER,root+"download",key));
        success(submit(OTHER,root+"favorite",Map.of("id",member,"value",true)));
        denied(submit(OTHER,root+"download",key));
        success(submit(OTHER,root+"favorite",Map.of("id",member,"value",false)));
        assertFalse(success(submit(OTHER,root+"list",query)).get(0).required("favorite").asBoolean());
        share.put("download",true);
        success(submit(HR,root+"share",share));
        assertEquals(pdf,success(submit(OTHER,root+"download",key)).asText());
        for(int i=0;i<2;i++) success(submit(OTHER,root+"favorite",Map.of("id",member,"value",true)));
        assertTrue(success(submit(OTHER,root+"list",query)).get(0).required("favorite").asBoolean());
        var plan=Map.of("id",member,"opening",job,"until",until);
        denied(submit(OTHER,root+"invite",plan));
        success(submit(HR,root+"unshare",Map.of("id",member,"employee",OTHER)));
        denied(submit(OTHER,root+"detail",key));
        denied(submit(OTHER,root+"download",key));
        assertEquals(0,success(submit(OTHER,root+"list",query)).size());
        success(submit(HR,root+"share",share));
        db.update("UPDATE t_talent_access SET until_at=now() WHERE member_id=?",member);
        denied(submit(OTHER,root+"download",key));
        assertCounts(1,1);
        success(submit(HR,root+"invite",plan));
        db.update("UPDATE t_talent_invite SET created_at=now()-interval '2 days',until_at=now()-interval '1 day' WHERE member_id=?",member);
        var expired=success(submit(HR,root+"detail",key)).required("history").get(0);
        assertEquals("EXPIRED",expired.required("status").asText());
        assertNotEquals(0,submit(HR,root+"verify",Map.of("id",member,"invite",expired.get("id").asLong(),
                "accepted",true,"evidence","late")).required("code").asInt());
        for(boolean accept:List.of(false,true)) {
            success(submit(HR,root+"invite",plan));
            long invite=success(submit(HR,root+"detail",key)).required("history").get(0).required("id").asLong();
            var convert=Map.of("id",member,"invite",invite);
            assertNotEquals(0,submit(HR,root+"convert",convert).required("code").asInt());
            success(submit(HR,root+"verify",Map.of("id",member,"invite",invite,"accepted",accept,"evidence","电话确认")));
            if (!accept) {
                assertNotEquals(0,submit(HR,root+"convert",convert).required("code").asInt());
                continue;
            }
            long result=success(submit(HR,root+"convert",convert)).asLong();
            assertEquals(result,success(submit(HR,root+"convert",convert)).asLong());
            assertEquals(pdf,success(perform(HR,get("/application/download/{id}",result))).asText());
            assertEquals("REFERRAL",db.queryForObject("SELECT source_code FROM t_application WHERE application_id=?",String.class,result));
        }
        success(submit(HR,root+"invite",plan));
        success(portal("consent",session,Map.of("granted",false,"purpose","TALENT","noticeVersion","TALENT-1","expectedEvent",event)));
        denied(submit(HR,root+"download",key));
        denied(submit(HR,root+"invite",plan));
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_talent_invite WHERE status='CANCELLED'",Integer.class));
        success(detail(HR,id));
        assertEquals(2,db.queryForObject("SELECT count(*) FROM t_application",Integer.class));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans={true,false})
    void reviewAndNewMaterialSerialize(boolean reviewFirst) throws Exception {
        assign(OTHER,FULL,false);
        var registration=input("screen-order");
        // Separate fictional candidates: do not exhaust the shared mailbox quota in the full class.
        registration.put("email","screen-order-"+reviewFirst+"@example.invalid");
        long id=success(register(HR,registration)).required("applicationId").asLong();
        String path="/application/screen/";
        String panel=path+"panel/"+id;
        String ref=success(submit(HR,"/application/portal/"+id,Map.of())).asText();
        var proofs=collectProofs();
        success(portal("request",null,Map.of("reference",ref)));
        String session=success(portal("verify",null,Map.of("reference",ref,"proof",proofs.get(0)))).asText();
        var initial=success(submit(HR,panel,Map.of()));
        success(submit(HR,path+"dispatch",Map.of("applicationId",id,"visitId",initial.get("visitId"),
                "resumeId",initial.get("resumeId"),"roundId",0,"employees",List.of(OTHER),
                "summary",List.of("软件开发"),"approved",true)));
        var task=success(submit(OTHER,path+"mine",Map.of())).get(0);
        success(submit(OTHER,path+"rate",Map.of("taskId",task.get("taskId"),"version",1,"score",4,
                "comment","sample","submit",true)));
        var round=success(submit(HR,panel,Map.of())).get("history").get(0).get("round").get("roundId");
        java.util.concurrent.Callable<JsonNode> review=()->submit(HR,path+"review",Map.of("applicationId",id,
                "roundId",round,"decision","PASS","basis","first version"));
        java.util.concurrent.Callable<JsonNode> supplement=()->portal("supplement",session,Map.of(
                "requestId",java.util.UUID.randomUUID().toString(),"resumeText","Updated material"));
        var responses=reviewFirst ? orderedWrites(review,supplement) : orderedWrites(supplement,review);
        if (reviewFirst) success(responses.get(1)); else denied(responses.get(1));
        assertEquals(1,count("SELECT count(*) FROM t_application_supplement"));
        assertEquals(reviewFirst?1:0,count("SELECT count(*) FROM t_screen_round WHERE decision='PASS'"));
        assertNotEquals(0,advance(HR,move(id,"old-screen")).get("code").asInt());
        assertNotEquals(initial.get("resumeId"),success(submit(HR,panel,Map.of())).get("resumeId"));
    }

    @Test
    void reassessment() throws Exception {
        assign(OTHER,FULL,false);
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN"),false);
        long id = add("recheck");
        String root = "/application/screen/";
        String panel = root+"panel/"+id;
        String ref = success(submit(HR,"/application/portal/"+id,Map.of())).asText();
        var proofs = collectProofs();
        success(portal("request",null,Map.of("reference",ref)));
        String session = success(portal("verify",null,Map.of("reference",ref,"proof",proofs.get(0)))).asText();
        long round = 0;
        long lastTask = 0;
        for (int n=1;n<=2;n++) {
            var context = success(submit(HR,panel,Map.of()));
            success(submit(HR,root+"dispatch",Map.of("applicationId",id,"visitId",context.get("visitId").asLong(),
                    "resumeId",context.get("resumeId").asLong(),"roundId",round,"employees",List.of(BACKUP,OTHER),
                    "summary",List.of("软件开发","相关项目经验"),"approved",true)));
            var history = success(submit(HR,panel,Map.of())).required("history");
            round = history.get(0).path("round").path("roundId").asLong();
            assertEquals(n,history.size());
            if (n==2) {
                assertEquals("RETURN",history.get(1).path("round").path("decision").asText());
                assertTrue(history.get(1).path("evaluations").get(0).path("submitted").asBoolean());
                denied(submit(OTHER,root+"rate",Map.of("taskId",lastTask,"version",1,"submit",false)));
            }
            var one = success(submit(OTHER,root+"mine",Map.of())).get(0);
            assertFalse(one.required("submitted").asBoolean());
            assertFalse(one.hasNonNull("score"));
            lastTask = one.required("taskId").asLong();
            success(submit(OTHER,root+"rate",Map.of("taskId",lastTask,"version",1,"score",1,"comment","private-score","submit",true)));
            var two = success(submit(BACKUP,root+"mine",Map.of())).get(0);
            assertFalse(success(submit(HR,panel,Map.of())).get("history").get(0).toString().contains("private-score"));
            assertFalse(two.toString().contains("private-score"));
            assertFalse(two.toString().contains(".pdf"));
            success(submit(BACKUP,root+"rate",Map.of("taskId",two.get("taskId").asLong(),"version",1,
                    "score",5,"comment","relevant","submit",true)));
            assertNotEquals(0,advance(HR,move(id,"blocked-"+n)).required("code").asInt());
            success(submit(HR,root+"review",Map.of("applicationId",id,"roundId",round,
                    "decision",n==1 ? "RETURN" : "PASS","basis","请补充项目经历")));
            if (n==1) {
                assertEquals("请补充项目经历",success(portal("profile",session,Map.of())).path("supplementRequest").asText());
                String asset = success(portal("upload",session,Map.of("name","姓名.pdf","pdf",syntheticPdf()))).required("assetId").asText();
                success(portal("supplement",session,Map.of("assetId",asset,"requestId",java.util.UUID.randomUUID().toString())));
                assertTrue(success(submit(OTHER,root+"mine",Map.of())).isEmpty());
                assertFalse(success(portal("profile",session,Map.of())).hasNonNull("supplementRequest"));
            }
        }
        success(advance(HR,move(id,"reviewed")));
        advancedOnce(id);
    }

    @Test
    void screening() throws Exception {
        assign(OTHER,FULL,false);
        assign(BACKUP,List.of("OPENING_READ","OPENING_REASSIGN"),false);
        long id = add("screen");
        String root = "/application/screen/";
        String panel = root+"panel/"+id;
        var context = success(submit(HR,panel,Map.of()));
        var form = new HashMap<String,Object>(Map.of("applicationId",id,"visitId",context.get("visitId").asLong(),
                "resumeId",context.get("resumeId").asLong(),"roundId",0,"employees",List.of(BACKUP),
                "summary",List.of("数据分析"),"approved",true));
        denied(submit(OTHER,panel,Map.of()));
        form.put("summary",List.of(CONTACT));
        assertNotEquals(0,submit(HR,root+"dispatch",form).required("code").asInt());
        form.put("summary",List.of("数据分析"));
        success(submit(HR,root+"dispatch",form));
        var first = success(submit(BACKUP,root+"mine",Map.of())).get(0);
        assertFalse(first.has("name") || first.has("applicationId") || first.has("assetId") || first.toString().contains(CONTACT));
        long task = first.get("taskId").asLong();
        long round = success(submit(HR,panel,Map.of())).path("history").get(0).path("round").path("roundId").asLong();
        var rating = Map.of("taskId",task,"version",1,"score",5,"comment","draft-only","submit",false);
        success(submit(BACKUP,root+"rate",rating));
        assertFalse(success(submit(HR,panel,Map.of())).toString().contains("draft-only"));
        assertNotEquals(0,advance(HR,move(id,"blocked")).required("code").asInt());
        form.put("roundId",round);
        form.put("replaceTask",task);
        form.put("employees",List.of(OTHER));
        success(submit(HR,root+"dispatch",form));
        denied(submit(BACKUP,root+"rate",rating));
        var next = success(submit(OTHER,root+"mine",Map.of())).get(0);
        success(submit(OTHER,root+"rate",Map.of("taskId",next.get("taskId").asLong(),"version",1,
                "score",4,"comment","meets criteria","submit",true)));
        var review = Map.of("applicationId",id,"roundId",round,"decision","PASS","basis","verified");
        denied(submit(OTHER,root+"review",review));
        success(submit(HR,root+"review",review));
        var progress = move(id,"next");
        var receipt = success(advance(HR,progress));
        assertEquals(receipt,success(advance(HR,progress)));
        advancedOnce(id);
    }

    private JsonNode advance(long actor, Map<String, Object> command) throws Exception {
        return submit(actor, "/application/advance", command);
    }

    @Test
    void baselineSeparateOpeningAssignmentsCannotCombineAdvanceRights() throws Exception {
        long id = add("assignment-bound");
        var move = move(id, "bound-advance");
        var otherJob = success(submit(HR, "/opening/create", Map.of("companyId", company,
                "departmentId", WEST, "title", "Another", "location", "West", "ownerEmployeeId", HR,
                "seatCount", 1, "requestId", "another-opening"))).required("openingId").asLong();
        var second = grant(company, "second-scope");
        second.put("actions", List.of("OPENING_READ", "APPLICATION_ADVANCE"));
        long otherAssignment = success(send(MANAGER, "grant", second)).required("assignmentId").asLong();

        // Same actor, same company, different owning assignments. Only the combined set could advance.
        assertEquals(1, db.update("UPDATE t_opening SET owner_assignment_id=? WHERE opening_id=?",
                otherAssignment, otherJob));
        assertEquals(1, db.update("UPDATE t_opening_seat SET owner_assignment_id=? WHERE opening_id=?",
                otherAssignment, otherJob));
        long first = firstAssignment.required("assignmentId").asLong();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                "APPLICATION_READ,OPENING_READ", first));
        denied(advance(HR, move));
        assertEquals(0, count("SELECT count(*) FROM t_advance_receipt"));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND stage='SCREENING'"));
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                "APPLICATION_ADVANCE,APPLICATION_READ,OPENING_READ", first));
        success(advance(HR, move));
        advancedOnce(id);
    }

    private void advancedOnce(long id) {
        assertEquals(1, count("SELECT count(*) FROM t_advance_receipt WHERE application_id=" + id));
        assertEquals(2, count("SELECT count(*) FROM t_stage_visit WHERE application_id=" + id));
        assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND stage='INTERVIEW'"
                + " AND application_id=" + id));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE stage='INTERVIEW' AND version=2"
                + " AND application_id=" + id));
    }

    @Test
    void simultaneousAdvances() throws Exception {
        long id = add("concurrent");
        var one = move(id, "one");
        var two = move(id, "two");
        var results = concurrently(() -> advance(HR, one), () -> advance(HR, two));
        int winner = results.get(0).required("code").asInt() == 0 ? 0 : 1;
        var receipt = success(results.get(winner));
        assertEquals("INTERVIEW", receipt.required("stage").asText());
        assertEquals(2, receipt.required("version").asInt());
        assertNotEquals(0, results.get(1 - winner).required("code").asInt());
        var original = winner == 0 ? one : two;
        assertEquals(receipt, success(advance(HR, original)));
        original.put("reason", "Changed");
        assertNotEquals(0, advance(HR, original).required("code").asInt());
        var again = move(id, "again");
        again.put("expectedVersion", 2);
        assertNotEquals(0, advance(HR, again).required("code").asInt());
        assertEquals("SCREENING", success(register(HR, input("concurrent"))).required("stage").asText());
        advancedOnce(id);
    }

    @Test
    void advanceRequiresExplicitVisitAndFlow() throws Exception {
        long id = add("explicit-visit");
        var command = move(id, "explicit");
        var other = success(register(HR,input("another-visit")));
        for (var omitted : List.of(List.of("flowVersion","visitId"),List.of("flowVersion"),List.of("visitId"))) {
            var incomplete = new HashMap<>(command);
            omitted.forEach(incomplete::remove);
            assertNotEquals(0,advance(HR,incomplete).required("code").asInt());
        }
        var wrong = new HashMap<>(command);
        wrong.put("visitId",other.required("visitId").asLong());
        assertNotEquals(0,advance(HR,wrong).required("code").asInt());
        wrong = new HashMap<>(command);
        wrong.put("flowVersion",2);
        assertNotEquals(0,advance(HR,wrong).required("code").asInt());
        assertNotEquals(0,submit(HR,"/application/queryPage",Map.of("openingId",opening,
                "stage","SCREENING","pageNum",1,"pageSize",10)).required("code").asInt());
        assertEquals(2,count("SELECT count(*) FROM t_application WHERE stage='SCREENING' AND version=1"));
        assertEquals(2,count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL"));
        assertEquals(0,count("SELECT count(*) FROM t_advance_receipt"));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_item"));
        success(advance(HR,command));
        advancedOnce(id);
    }

    private static String receiptHash(String payload) throws Exception {
        var bytes = payload.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void currentAdvanceDigestPreservesTheOriginalVisitAndRejectsOccupiedKeys() throws Exception {
        long id = add("receipt");
        var command = move(id,"current-request");
        var result = success(advance(HR,command));
        // Independent expectation for the 056 current contract, including null framing.
        StringBuilder payload = new StringBuilder();
        for (String field : List.of("applicationId", "targetStage", "expectedVersion", "reason")) {
            var value = command.get(field).toString();
            payload.append(value.length()).append(':').append(value);
        }
        var visit = command.get("visitId").toString();
        var expected = receiptHash("1:2" + "7:ADVANCE" + "64:" + receiptHash(payload.toString())
                + "1:1" + visit.length() + ":" + visit + "-1:");
        assertEquals(expected,db.queryForObject("""
            SELECT content_digest FROM t_advance_receipt WHERE request_id='current-request'
            AND digest_version=2 AND source_visit_id=? AND result_visit_id=?
            """,String.class,command.get("visitId"),result.required("visitId").asLong()));
        assertEquals(result,success(advance(HR,command)));
        // An occupied request number must never become eligible for a new write.
        assertEquals(1, db.update("""
                UPDATE t_advance_receipt SET digest_version=1,source_visit_id=NULL,result_visit_id=NULL,
                    target_stage=NULL WHERE request_id='current-request'
                """));
        assertNotEquals(0, advance(HR, command).required("code").asInt());
        long other = add("another");
        assertNotEquals(0,advance(HR,move(other,"current-request")).required("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_advance_receipt"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE stage='SCREENING'"));
        advancedOnce(id);
    }

    @Test
    void retryRequiresCurrentAssignment() throws Exception {
        long id = add("retry");
        var command = move(id, "retry");
        var results = concurrently(() -> advance(HR, command), () -> advance(HR, command));
        assertEquals(success(results.get(0)), success(results.get(1)));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "revoked")));
        denied(advance(HR, command));
        denied(board(HR, "INTERVIEW", 1));
        advancedOnce(id);
    }

    @Test
    void boardFiltersAndOrdersBeforePaging() throws Exception {
        long first = add("first");
        long second = add("second");
        long third = add("third");
        db.update("UPDATE t_stage_visit SET entered_at=statement_timestamp() - interval '1 hour'");
        db.update("UPDATE t_stage_visit SET entered_at=statement_timestamp() WHERE application_id=?", first);
        int number = 0;
        for (long expected : List.of(first, third, second)) {
            var visible = success(board(HR, "SCREENING", ++number));
            assertEquals(3, visible.required("total").asInt());
            assertEquals(1, visible.required("list").size());
            var card = visible.required("list").get(0);
            assertEquals(expected, card.required("applicationId").asLong());
            assertTrue(card.required("canAdvance").asBoolean());
            assertTrue(card.hasNonNull("enteredAt"));
            noPrivateText(card);
        }
        assertEquals(0, success(board(HR, "INTERVIEW", 1)).required("total").asInt());
        success(advance(HR, move(first, "go")));
        assertEquals(2, success(board(HR, "SCREENING", 1)).required("total").asInt());
        var interview = success(board(HR, "INTERVIEW", 1));
        assertEquals(1, interview.required("total").asInt());
        assertFalse(interview.required("list").get(0).required("canAdvance").asBoolean());
    }

    private void allowReading(long id, JsonNode assignment) {
        db.update("""
                INSERT INTO t_application_reader(company_id,application_id,assignment_id,owner_assignment_id)
                VALUES (?,?,?,?)
                """, company, id, assignment.required("assignmentId").asLong(),
                firstAssignment.required("assignmentId").asLong());
    }

    @Test
    void readerSeesOnlyOneSubmission() throws Exception {
        var reader = assign(OTHER, FULL, true);
        long first = add("visible");
        var form = input("hidden");
        form.put("reuseApplicationId", first);
        long hidden = success(register(HR, form)).required("applicationId").asLong();
        denied(board(OTHER, "SCREENING", 1));
        allowReading(first, reader);
        var visible = success(board(OTHER, "SCREENING", 1));
        assertEquals(1, visible.required("total").asInt());
        var card = visible.required("list").get(0);
        assertEquals(first, card.required("applicationId").asLong());
        assertFalse(card.required("canAdvance").asBoolean());
        assertEquals(0, success(board(OTHER, "SCREENING", 2)).required("list").size());
        var resumes = success(page(OTHER, opening));
        assertEquals(1, resumes.required("total").asInt());
        assertEquals(first, resumes.required("list").get(0).required("applicationId").asLong());
        noPrivateText(success(detail(OTHER, first)));
        denied(detail(OTHER, hidden));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(advance(OTHER, move(first, "forbidden")));
        form.put("requestId", "reader-reuse");
        denied(register(OTHER, form));
        success(advance(HR, move(hidden, "move-hidden")));
        assertEquals(0, success(board(OTHER, "INTERVIEW", 1)).required("total").asInt());
        assertEquals(1, success(board(OTHER, "SCREENING", 1)).required("total").asInt());
        success(send(MANAGER, "revoke", revoke(reader, "end-reader")));
        denied(board(OTHER, "SCREENING", 1));
        denied(detail(OTHER, first));
    }

    @Test
    void readerWithoutResumeAccessLosesBoardAfterOwnerRevocation() throws Exception {
        var reader = assign(OTHER, List.of("OPENING_READ", "APPLICATION_READ"), false);
        long id = add("reader");
        allowReading(id, reader);
        assertEquals(1, success(board(OTHER, "SCREENING", 1)).required("total").asInt());
        denied(detail(OTHER, id));
        denied(page(OTHER, opening));
        denied(advance(OTHER, move(id, "reader")));
        success(send(MANAGER, "revoke", revoke(firstAssignment, "end-owner")));
        denied(board(OTHER, "SCREENING", 1));
    }

    @Test
    void invalidAdvanceAndVisitFailure() throws Exception {
        long id = add("failure");
        var command = move(id, "failed");
        for (var change : List.of(Map.entry("targetStage", "HIRED"), Map.entry("expectedVersion", 2),
                Map.entry("reason", "x".repeat(201)))) {
            var invalid = new HashMap<>(command);
            invalid.put(change.getKey(), change.getValue());
            assertNotEquals(0, advance(HR, invalid).required("code").asInt());
        }
        denied(advance(ADMIN, command));
        db.execute("ALTER TABLE t_stage_visit ADD CONSTRAINT fixture_interview CHECK (stage <> 'INTERVIEW')");
        try {
            assertNotEquals(0, advance(HR, command).required("code").asInt());
            assertCounts(1, 1);
            assertEquals(0, count("SELECT count(*) FROM t_advance_receipt"));
            assertEquals(1, count("SELECT count(*) FROM t_stage_visit WHERE exited_at IS NULL AND next_stage IS NULL"));
            assertEquals(1, count("SELECT count(*) FROM t_application WHERE version=1 AND stage='SCREENING'"));
        } finally {
            db.execute("ALTER TABLE t_stage_visit DROP CONSTRAINT fixture_interview");
        }
        success(advance(HR, command));
        advancedOnce(id);
    }

    @Test
    void historyUsesVisitTimes() throws Exception {
        long id = add("dates");
        success(advance(HR, move(id, "next")));
        var visits = success(detail(HR, id)).required("history");
        assertEquals(2, visits.size());
        var initial = visits.get(0);
        var interview = visits.get(1);
        assertEquals("SCREENING", initial.required("stage").asText());
        assertEquals("INTERVIEW", initial.required("nextStage").asText());
        assertEquals("SCREENING", interview.required("previousStage").asText());
        assertEquals("INTERVIEW", interview.required("stage").asText());
        assertEquals(initial.required("exitedAt"), interview.required("enteredAt"));
        assertTrue(initial.hasNonNull("exitRecordedAt"));
        assertFalse(interview.hasNonNull("exitRecordedAt"));
        var reader = assign(OTHER, FULL, true);
        allowReading(id, reader);
        var limited = success(detail(OTHER, id)).required("history").required(0);
        assertFalse(limited.hasNonNull("exitRecordedAt"));
        assertFalse(limited.hasNonNull("reason"));
        assertFalse(interview.hasNonNull("exitedAt"));
        assertEquals(1, interview.required("flowVersion").asInt());
        assertNotEquals(initial.required("visitId"), interview.required("visitId"));
        // China local 10:00 on the fourth to 10:00 on the fifth, independent of date-only application.
        db.update("UPDATE t_application SET accepted_at='2025-01-04 10:00:00+08' WHERE application_id=?", id);
        db.update("""
                UPDATE t_stage_visit SET entered_at='2025-01-04 10:00:00+08', exited_at='2025-01-05 10:00:00+08'
                WHERE application_id=? AND stage='SCREENING'
                """, id);
        db.update("""
                UPDATE t_stage_visit SET entered_at='2025-01-05 10:00:00+08'
                WHERE application_id=? AND stage='INTERVIEW'
                """, id);
        var detail = success(detail(HR, id));
        assertEquals("2025-01-02", detail.required("appliedDate").asText());
        assertFalse(detail.hasNonNull("appliedAt"));
        assertEquals(86400, detail.required("history").get(0).required("durationSeconds").asLong());
        assertTrue(detail.required("history").get(1).required("durationSeconds").asLong() > 86400);
    }

    @Test
    void auditExcludesResumeAndContactOnWriteReadAndRefusal() throws Exception {
        var markers = new String[]{PHONE, CONTACT, "Private résumé", "Fixture Candidate", "confirmed-audit"};
        success(audited(HR, get("/opening/detail/{id}", opening), null, markers));
        var request = post("/application/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(input("audit")));
        long id = success(audited(HR, request, null, markers)).required("applicationId").asLong();
        var view = success(audited(HR, get("/application/detail/{id}", id), null, markers));
        assertEquals(TEXT, view.required("resumeText").asText());
        var refusal = audited(OTHER, get("/application/detail/{id}", id), null, markers);
        denied(refusal);
        noPrivateText(refusal);
        assertEquals(refusal, detail(OTHER, Long.MAX_VALUE));
        assertEquals(perform(OTHER, get("/opening/detail/{id}", opening)),
                perform(OTHER, get("/opening/detail/{id}", Long.MAX_VALUE)));
    }
}
