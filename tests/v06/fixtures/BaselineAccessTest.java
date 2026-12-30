package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.openats.modules.offer.config.OfferProperties;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Loaded only by tests/v06/baseline_access.py with the pinned 048 fixture. */
class BaselineAccessTest extends ManagementPostgresFixture {
    private final ObjectMapper json = new ObjectMapper();
    private final Map<Long,String> sessions = new HashMap<>();

    private JsonNode call(long actor, MockHttpServletRequestBuilder request) throws Exception {
        var session = sessions.computeIfAbsent(actor,id -> bean(StaffSessions.class).issue(id,LoginDeviceEnum.PC));
        var response = mvc.perform(request.header("Authorization","Bearer "+session)).andReturn().getResponse();
        assertEquals(200,response.getStatus());
        return json.readTree(response.getContentAsByteArray());
    }

    private JsonNode send(long actor,String path,Map<String,?> body) throws Exception {
        return call(actor,post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode ok(JsonNode result) {
        assertEquals(0,result.required("code").asInt(),() -> result.path("msg").asText());
        return result.path("data");
    }

    private void rejected(JsonNode result) {
        assertNotEquals(0,result.required("code").asInt());
        assertFalse(result.hasNonNull("data"));
        assertFalse(result.toString().contains("example.invalid"));
    }

    private void policy(boolean current) {
        var a = new RecruitingApprovalProperties.Approval();
        a.setApprovalRef("v06-a");
        a.setCompanyName("甲");
        a.setDepartmentIds(List.of(1L,2L));
        a.setAdminEmployeeId(2L);
        a.setMemberEmployeeIds(List.of(2L,3L,4L,5L,6L,7L,8L,9L,10L,11L,12L,13L,14L,15L,18L));
        a.setApproverEmployeeIds(List.of(7L));
        a.setInterviewerEmployeeIds(List.of(6L,8L,9L));
        a.setManagerEmployeeIds(List.of(4L,10L,18L));
        a.setFields(List.of("CONTACT","SALARY"));
        var actions = new ArrayList<>(List.of("OPENING_READ","OPENING_CONFIDENTIAL_READ","OPENING_REASSIGN","OFFER_REASSIGN",
                "APPLICATION_READ","APPLICATION_REGISTER","APPLICATION_ADVANCE","APPLICATION_RETURN_STAGE",
                "APPLICATION_PAUSE","APPLICATION_RESUME","APPLICATION_CASE_CREATE","RESUME_READ","RESUME_REUSE",
                "INTERVIEW_SCHEDULE","INTERVIEW_ATTENDANCE","INTERVIEW_RESULT","OFFER_READ","OFFER_CREATE","SALARY_WRITE",
                "OFFER_ISSUE","OFFER_RESPOND","OFFER_ARRIVAL","OFFER_RELEASE","ONBOARD_EXPORT","OFFER_APPROVE"));
        if (current) actions.addAll(List.of("APPLICATION_MIGRATE","APPLICATION_MIGRATE_REVERT"));
        a.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(a));
        var rule = new OfferProperties.Rule();
        rule.setCompanyId(1L);
        rule.setDepartmentId(1L);
        rule.setIssueEnabled(true);
        rule.setVersion("v1");
        rule.setApprovalMode("SINGLE");
        bean(OfferProperties.class).setRules(List.of(rule));
    }

    private void originals() throws Exception {
        String download = "/application/download/";
        assertEquals("sample",ok(call(3,get("/application/preview/1"))).asText());
        assertArrayEquals(Files.readAllBytes(Path.of("original.pdf")),
                Base64.getDecoder().decode(ok(call(3,get(download+1))).asText()));
        db.execute(Files.readString(Path.of("supplement.sql")));
        assertArrayEquals(Files.readAllBytes(Path.of("scan.pdf")),
                Base64.getDecoder().decode(ok(call(3,get(download+1))).asText()));
        assertArrayEquals(Files.readAllBytes(Path.of("original.pdf")),
                Base64.getDecoder().decode(ok(call(15,get(download+2))).asText()));
        for (long id : List.of(1L,2L,4L,5L,6L,7L,10L,11L,12L,13L,14L,15L,16L,18L))
            rejected(call(id,get(download+1)));
        rejected(call(3,get(download+2)));
        rejected(call(5,get("/application/detail/3")));
        var key = Map.of("id",1);
        String talent = "/application/talent/";
        assertFalse(ok(send(5,talent+"detail",key)).required("download").asBoolean());
        rejected(send(5,talent+"download",key));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(5,334)");
        rejected(send(5,talent+"download",key));
        db.update("UPDATE t_talent_access SET downloadable=true WHERE member_id=1 AND employee_id=5");
        assertArrayEquals(Files.readAllBytes(Path.of("scan.pdf")),
                Base64.getDecoder().decode(ok(send(5,talent+"download",key)).asText()));
        db.update("UPDATE t_talent_access SET until_at=clock_timestamp() WHERE member_id=1 AND employee_id=5");
        rejected(send(5,talent+"detail",key));
        rejected(send(5,talent+"download",key));
        db.update("DELETE FROM t_role_menu WHERE role_id=5 AND menu_id=334");
    }

    private void interviews() throws Exception {
        for (int id : List.of(2,3)) {
            var q = Map.of("interviewId",id);
            for (long actor : List.of(3L,6L,9L)) {
                var review = ok(send(actor,"/interview/reviewSummary",q));
                assertEquals(2,review.required("submittedCount").asInt());
                for (int scorer : List.of(6,9))
                    assertEquals(actor==scorer,review.toString().contains("作者私注"+scorer));
            }
            rejected(send(8,"/interview/reviewSummary",q));
            var observer = db.queryForObject("""
                SELECT participation_id FROM t_interview_participation
                WHERE interview_id=? AND participant_role='OBSERVER'
                """,Long.class,id);
            rejected(send(8,"/interview/result",Map.of("operation","EVALUATION","participationId",observer,
                    "expectedVersion",1,"requestId","observer-"+id,"score",3,"conclusion","fixture")));
        }
        assertEquals(6,db.queryForObject("SELECT count(*) FROM t_interview_evaluation",Integer.class));
    }

    private JsonNode inbox(long actor) throws Exception {
        return ok(send(actor,"/workbench/queryPage",Map.of("scope","MINE","companyId",1,"pageNum",1,"pageSize",100)));
    }

    private JsonNode report() throws Exception {
        var query=Map.of("company",1,"department",1,"openings",List.of(1),"start","2024-03-01","end","2024-03-10");
        var result=ok(send(3,"/application/report/query",query)).required("result");
        assertEquals(16,result.required("applications").asInt());
        return result;
    }

    private void roleViews(boolean current) throws Exception {
        var rows=new TreeMap<Long,Map<String,Object>>();
        for (long actor : List.of(1L,2L,3L,4L,5L,6L,7L,8L,9L,10L,11L,12L,13L,14L,15L,16L,18L)) {
            var permissions=db.queryForList("""
                SELECT web_perms FROM t_menu JOIN t_role_menu USING(menu_id)
                JOIN t_role_employee USING(role_id) WHERE employee_id=? AND web_perms IS NOT NULL
                """,String.class,actor);
            var jobs=new ArrayList<JsonNode>();
            for (long id : List.of(1L,2L)) {
                var result=call(actor,get("/opening/detail/"+id));
                boolean expected=id==1 ? Set.of(3L,4L,10L,18L).contains(actor) : actor==15;
                if (expected) {
                    var detail=ok(result);
                    assertEquals(id,detail.required("openingId").asLong());
                    jobs.add(detail);
                } else {
                    rejected(result);
                    assertFalse(result.toString().contains("保密岗"));
                }
            }
            var companies=ok(call(actor,get("/recruiting/context"))).required("companies");
            rows.put(actor,Map.of("actor",actor,"permissions",permissions,"companies",companies,"jobs",jobs));
        }
        Files.writeString(Path.of("roles.json"),json.writeValueAsString(rows));
        if (current) {
            // An isolated button must not expose counts on another department's job.
            db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (2,404),(4,404),(15,404),(16,404)");
            for (long actor : List.of(1L,2L,4L,15L,16L))
                rejected(send(actor,"/application/migration/preview",Map.of("openingId",1)));
            rejected(send(3,"/application/migration/preview",Map.of("openingId",2)));
        }
    }

    private void migrate() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(3,404),(3,405),(3,406)");
        db.update("""
                UPDATE t_recruiting_assignment SET actions=actions||',APPLICATION_MIGRATE,APPLICATION_MIGRATE_REVERT'
                WHERE assignment_id=3
                """);
        db.update("""
                UPDATE t_opening SET flow_revision_id=(SELECT flow_revision_id FROM t_flow_revision
                    WHERE company_id=1 AND flow_version=3) WHERE opening_id=1
                """);
        var root="/application/migration/";
        var p=ok(send(3,root+"preview",Map.of("openingId",1)));
        var blocked=new TreeMap<Integer,String>();
        for (var item:p.required("rows"))
            if (item.hasNonNull("blocker")) blocked.put(item.required("applicationId").asInt(),item.get("blocker").asText());
        assertEquals(Map.ofEntries(Map.entry(6,"PAUSED"),Map.entry(7,"SCREEN"),Map.entry(8,"INTERVIEW"),
                Map.entry(9,"INTERVIEW"),Map.entry(11,"CASE"),Map.entry(12,"OFFER"),Map.entry(13,"COMMITMENT"),
                Map.entry(14,"COMMITMENT"),Map.entry(15,"TERMINAL"),Map.entry(16,"TERMINAL"),Map.entry(17,"COMMITMENT")),blocked);
        var old = report();
        for (boolean undo : List.of(false,true)) {
            var q = Map.of("openingId",1,"ids",List.of(5,10));
            p=ok(send(3,root+(undo ? "revertPreview" : "preview"),q));
            assertTrue(p.required("allowed").asBoolean());
            var result = ok(send(3,root+(undo ? "revert" : "execute"),Map.of("openingId",1,"mappings",p.required("rows"),
                    "requestId","check-"+undo,"reason","测试","previewDigest",p.required("digest").asText())));
            assertEquals(2,result.size());
            assertEquals(old,report());
            var work=inbox(3).toString();
            assertFalse(work.contains("SCREENING-51\""));
            assertTrue(work.contains("SCREENING-"+result.get(0).required("targetVisitId").asLong()));
            assertEquals(0,db.queryForObject("SELECT count(*) FROM t_interview_invite_item",Integer.class));
            assertEquals(5,db.queryForObject("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL",Integer.class));
        }
        assertEquals(5,ok(call(3,get("/application/detail/10"))).required("history").size());
    }

    @Test
    void frozenRights() throws Exception {
        var resource=BaselineAccessTest.class.getResource("/ip2region.xdb");
        org.openats.common.util.IpAddressUtils.init(Path.of(resource.toURI()).toString());
        boolean current = db.queryForObject("SELECT to_regclass('t_flow_migration_item') IS NOT NULL",Boolean.class);
        policy(current);
        originals();
        interviews();
        report();
        assertTrue(inbox(3).toString().contains("SCREENING-51"));
        assertFalse(inbox(3).toString().contains("SCREENING-61"));
        assertTrue(inbox(7).toString().contains("APPROVE-1-1-1"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(3,359)");
        rejected(send(3,"/offer/decide",Map.of("offerId",1,"decision","APPROVED","contentVersion",1,
                "taskVersion",1,"roundNo",1,"ruleVersion","v1","requestId","self-review")));
        assertEquals("PENDING",db.queryForObject("SELECT status FROM t_offer_review WHERE offer_id=1",String.class));
        assertEquals(0,db.queryForObject("SELECT count(*) FROM t_offer_review_event WHERE offer_id=1",Integer.class));
        assertEquals(5,db.queryForObject("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NULL",Integer.class));
        for (long n:List.of(1L,2L,3L,4L,5L,6L)) {
            var offer = ok(call(3,get("/offer/detail/"+n)));
            assertEquals(n,offer.required("offerId").asLong());
            if (n==2) {
                assertEquals(2,offer.required("issueSeq").asInt());
                assertEquals("10002.11",offer.required("amount").asText());
            }
            if (n==4) assertEquals("2024-03-09",offer.required("actualDate").asText());
            if (n==6) assertEquals("ABANDONED",offer.required("dispatchState").asText());
            rejected(call(15,get("/offer/detail/"+n)));
        }
        if (current) migrate();
        roleViews(current);
        var detail=ok(call(3,get("/application/detail/1")));
        assertTrue(detail.hasNonNull("email"));
        var reader=ok(call(5,get("/application/detail/1")));
        assertFalse(reader.hasNonNull("email"));
        Files.writeString(Path.of("projections.json"),json.writeValueAsString(Map.of("a1",detail,"reader",reader,
                "a3",ok(call(3,get("/application/detail/3"))),"paused",ok(call(3,get("/application/detail/6"))),
                "history",ok(call(3,get("/application/detail/10"))))));
        rejected(call(3,get("/application/detail/2")));
        rejected(call(15,get("/application/detail/1")));
        var handoff=Map.of("openingId",1,"ownerEmployeeId",5,"previousAssignmentId",3,
                "expectedVersion",1,"reason","handoff","requestId","handoff");
        rejected(send(4,"/opening/reassign",handoff));
        assertEquals(3,db.queryForObject("SELECT owner_employee_id FROM t_opening WHERE opening_id=1",Integer.class));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(5,353)");
        ok(send(4,"/opening/reassign",handoff));
        if (current) rejected(send(3,"/application/migration/preview",Map.of("openingId",1)));
        rejected(call(3,get("/application/detail/1")));
        rejected(call(3,get("/application/download/1")));
        assertTrue(ok(call(5,get("/application/detail/1"))).hasNonNull("email"));
        rejected(call(5,get("/application/download/1")));
        Files.writeString(Path.of("successor.json"),ok(call(5,get("/application/detail/1"))).toString());
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=3");
        rejected(call(3,get("/application/detail/1")));
        ok(call(5,get("/application/detail/1")));
    }
}
