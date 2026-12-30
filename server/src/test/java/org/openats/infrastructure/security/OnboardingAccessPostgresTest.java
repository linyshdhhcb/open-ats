package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class OnboardingAccessPostgresTest extends OfferPostgresFixture {
    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void joiningJourney(boolean single) throws Exception {
        var draft=command("journey",application,seat);
        if (single) {
            var decision=requestReview(draft,enableReview());
            success(submit(BACKUP,"/offer/decide",decision));
        } else allowIssue();
        var issued=success(issue(draft));
        long id=issued.required("offerId").asLong();
        String token=java.util.UUID.randomUUID().toString();
        String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        db.update("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,session_hash,session_until)
                VALUES (?,?,'fixture@example.invalid',repeat('b',64),?,now()+interval '10 minutes')
                """,company,application,hash);
        var profile=success(portalAction("profile",token,Map.of()));
        var offer=profile.required("offer");
        assertEquals("2035-03-12",offer.required("agreedDate").asText());
        var answer=new HashMap<String,Object>(Map.of("offerId",id,"contentVersion",1,
                "occupationId",offer.required("occupationId").asLong(),"decision","ACCEPT","version",2));
        rejected(portalAction("respond",token,answer));
        answer.put("issueSeq",offer.required("issueSeq").asInt());
        var accepted=success(portalAction("respond",token,answer));
        assertTrue(accepted.hasNonNull("joining"));
        var confirm=Map.of("offerId",id,"version",3,"operation","CONFIRM","reason","confirmed date");
        rejected(portalAction("joining","invalid",confirm));
        assertTrue(success(portalAction("joining",token,confirm)).required("joining").required("planConfirmed").asBoolean());
        var delay=Map.of("offerId",id,"version",4,"operation","DELAY","reason","relocation","date","2035-06-30");
        success(portalAction("joining",token,delay));
        assertEquals("relocation",success(detail(HR,id)).required("delayReason").asText());
        assertFalse(detail(BACKUP,id).toString().contains("relocation"));
        db.update("DELETE FROM t_role_menu WHERE role_id=43007 AND menu_id=368");
        assertFalse(success(detail(HR,id)).hasNonNull("delayReason"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,368)");
        var decline=Map.of("offerId",id,"version",5,"operation","DECLINE","reason","internal reason");
        rejected(portalAction("joining",token,decline));
        success(submit(HR,"/offer/joining",decline));
        assertFalse(success(detail(HR,id)).hasNonNull("delayReason"));
        var candidate=success(portalAction("profile",token,Map.of()));
        assertFalse(candidate.toString().contains("internal reason"));
        assertEquals("2035-03-12",candidate.required("joining").required("plannedDate").asText());
        for (String operation:List.of("MANUAL","RECEIVED"))
            success(submit(HR,"/offer/handoff",Map.of("companyId",company,"offerId",id,"version",6,
                    "operation",operation,"evidence","verified")));
        var arrive=arrival(issued,success(detail(HR,id)));
        arrive.put("expectedVersion",6);
        rejected(submit(BACKUP,"/offer/confirmArrival",arrive));
        success(submit(HR,"/offer/confirmArrival",arrive));
        success(submit(HR,"/offer/confirmArrival",arrive));
        rejected(portalAction("joining",token,Map.of("offerId",id,"version",7,"operation","ABANDON","reason","late")));
        assertEquals(1,count("select count(*) from t_application where stage='ARRIVED'"));
        assertEquals(1,count("select count(*) from t_opening_seat where status='FILLED'"));
    }

    @Test
    void handoff() throws Exception {
        var issue=issued("file");
        success(respond(reply(issue,"ACCEPT")));
        var cmd=new HashMap<String,Object>(Map.of("companyId",company,"offerId",issue.required("offerId").asLong(),
                "version",3,"operation","MANUAL","evidence","verified"));
        String route="/offer/handoff";
        rejected(submit(BACKUP,route,cmd));
        success(submit(HR,route,cmd));
        cmd.put("operation","RECEIVED");
        success(submit(HR,route,cmd));
        cmd.put("operation","EXPORT");
        var csv=success(submit(HR,route,cmd)).asText().strip()+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        csv+="\n"+csv.lines().toList().get(1)+"\nunknown";
        cmd.put("csv",csv);
        cmd.put("operation","PREVIEW");
        var preview=success(submit(HR,route,cmd));
        assertEquals(1,preview.required("accepted").size());
        assertEquals(2,preview.required("rejected").size());
        assertEquals(0,count("select count(*) from t_onboarding where verified_at is not null"));
        cmd.put("operation","IMPORT");
        cmd.put("token",preview.required("token").asText());
        cmd.put("line",2);
        rejected(submit(BACKUP,route,cmd));
        cmd.put("csv",csv+"x");
        rejected(submit(HR,route,cmd));
        cmd.put("csv",csv);
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",",ACTIONS.stream().filter(a -> !a.equals("OFFER_ARRIVAL")).sorted().toList()),owner.required("assignmentId").asLong());
        rejected(submit(HR,route,cmd));
        assertEquals(0,count("select count(*) from t_onboarding where verified_at is not null"));
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",",ACTIONS.stream().sorted().toList()),owner.required("assignmentId").asLong());
        success(submit(HR,route,cmd));
        success(submit(HR,route,cmd));
        assertEquals(1,count("select count(*) from t_onboarding_handoff where channel='IMPORT'"));
        checkRestore();
    }

    @Test
    void joiningPlan() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43007,334)");
        var issue=issued("joining");
        success(respond(reply(issue,"ACCEPT")));
        long id=issue.required("offerId").asLong();
        var date=java.time.LocalDate.now().plusDays(60);
        long portal=db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('b',64)) RETURNING access_id
                """,Long.class,company,application);
        var service=bean(org.openats.modules.application.api.Joining.class);
        var plan=service.plan(application);
        var cmd=new HashMap<String,Object>(Map.of("offerId",id,"version",plan.version(),"operation","PLAN","reason","verified","date",date.toString()));
        if (plan.plannedDate()==null) success(submit(HR,"/offer/joining",cmd));
        plan=service.plan(application);
        var day=plan.plannedDate().plusDays(200);
        var delay=new org.openats.modules.application.api.Joining.Command(id,plan.version(),"DELAY","travel",day,null,null);
        assertFalse(service.apply(company,application+1,portal,delay));
        assertTrue(service.apply(company,application,portal,delay));
        assertEquals(plan.plannedDate(),service.plan(application).plannedDate());
        cmd.put("operation","APPROVE");
        cmd.put("version",plan.version()+1);
        rejected(submit(BACKUP,"/offer/joining",cmd));
        success(submit(HR,"/offer/joining",cmd));
        assertEquals(day,service.plan(application).plannedDate());
        var bytes=new java.io.ByteArrayOutputStream();
        try (var pdf=new org.apache.pdfbox.pdmodel.PDDocument()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(bytes);
        }
        String content=java.util.Base64.getEncoder().encodeToString(bytes.toByteArray());
        for (int v=0;v<2;v++) {
            var upload=new org.openats.modules.application.api.Joining.Command(id,plan.version()+2+v,"UPLOAD","doc",null,null,content);
            assertTrue(service.apply(company,application,portal,upload));
        }
        cmd.put("version",plan.version()+4);
        cmd.put("operation","DOWNLOAD");
        cmd.put("revision",1);
        rejected(submit(BACKUP,"/offer/joining",cmd));
        assertEquals(content,success(submit(HR,"/offer/joining",cmd)).asText());
        cmd.put("operation","VERIFY");
        rejected(submit(HR,"/offer/joining",cmd));
        cmd.put("revision",2);
        success(submit(HR,"/offer/joining",cmd));
        checkRestore();
        var abandon=new org.openats.modules.application.api.Joining.Command(id,plan.version()+5,"ABANDON","travel",null,null,null);
        assertTrue(service.apply(company,application,portal,abandon));
        assertNull(service.plan(application));
        var release=action(issue,plan.version().intValue()+6,"abandon");
        release.put("operation","RELEASE");
        release.put("issueSeq",1);
        success(submit(HR,"/offer/settle",release));
    }

    @Test
    void confidentialReleaseScope() throws Exception {
        var grant = grant(company, "grant-supervisor");
        grant.put("employeeId", OTHER);
        grant.put("roleCode", "R03");
        grant.put("actions", List.of("OFFER_REASSIGN"));
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var issued = issued("confidential");
        assertTrue(register("after-last-seat") > 0);
        long id = issued.required("offerId").asLong();
        success(respond(reply(issued, "REJECT")));
        var view = success(detail(OTHER, id));
        var body = action(issued, 3, "move-before-change");
        body.put("responseId", view.required("responseId").asLong());
        body.put("previousAssignmentId", view.required("handlerAssignmentId").asLong());
        body.put("newEmployeeId", BACKUP);
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_RELEASE")).sorted().toList();
        db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong());
        var preview = Map.of("openingId", opening, "expectedVersion", 1, "confidential", true);
        assertFalse(success(submit(HR, "/opening/changePreview", preview)).required("allowed").asBoolean());
        var restrict = Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true);
        rejected(submit(HR, "/opening/setConfidentiality", restrict));
        success(submit(OTHER, "/offer/reassign", body));
        assertTrue(success(submit(HR, "/opening/changePreview", preview)).required("allowed").asBoolean());
        success(submit(HR, "/opening/setConfidentiality", restrict));
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
        rejected(detail(OTHER, id));
        rejected(submit(OTHER, "/offer/reassign", body));
        var assigned = success(detail(BACKUP, id));
        assertEquals(1, filtered(BACKUP, "PENDING_RELEASE").required("total").asInt());
        rejected(submit(OTHER, "/offer/confirmRelease", release(issued, assigned)));
        success(submit(BACKUP, "/offer/confirmRelease", release(issued, assigned)));
    }

    @Test
    void refusalReassignmentIsScoped() throws Exception {
        var grant = grant(company, "grant-supervisor");
        grant.put("employeeId", OTHER);
        grant.put("roleCode", "R03");
        grant.put("actions", List.of("OFFER_REASSIGN"));
        grant.put("fields", List.of());
        success(send(MANAGER, "grant", grant));
        var issued = issued("reassign");
        long id = issued.required("offerId").asLong();
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
        success(respond(reply(issued, "REJECT")));
        rejected(respond(reply(issued, "ACCEPT")));
        responseFacts(false);
        var pending = filtered(OTHER, "PENDING_RELEASE");
        assertEquals(1, pending.required("total").asInt());
        hidden(pending);
        var view = success(detail(OTHER, id));
        hidden(view);
        assertTrue(view.required("canReassign").asBoolean());
        assertFalse(view.required("canRelease").asBoolean());
        var body = action(issued, 3, "reassign");
        body.put("responseId", view.required("responseId").asLong());
        body.put("previousAssignmentId", view.required("handlerAssignmentId").asLong());
        body.put("newEmployeeId", BACKUP);
        rejected(submit(HR, "/offer/reassign", body));
        rejected(submit(OTHER, "/offer/confirmRelease", release(issued, view)));
        var invalid = new HashMap<>(body);
        invalid.put("newEmployeeId", SECOND_MANAGER);
        rejected(submit(OTHER, "/offer/reassign", invalid));
        invalid = new HashMap<>(body);
        invalid.put("previousAssignmentId", 999999L);
        rejected(submit(OTHER, "/offer/reassign", invalid));
        var receipt = success(submit(OTHER, "/offer/reassign", body));
        assertEquals(4, receipt.required("version").asInt());
        assertEquals(receipt, success(submit(OTHER, "/offer/reassign", body)));
        responseFacts(false);
        var assigned = success(detail(BACKUP, id));
        hidden(assigned);
        assertEquals(BACKUP, assigned.required("handlerEmployeeId").asLong());
        assertEquals(view.required("responseId"), assigned.required("responseId"));
        assertTrue(assigned.required("canRelease").asBoolean());
        assertEquals(1, filtered(BACKUP, "PENDING_RELEASE").required("total").asInt());
        var command = release(issued, assigned);
        rejected(submit(HR, "/offer/confirmRelease", command));
        responseFacts(false);
        success(submit(BACKUP, "/offer/confirmRelease", command));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OPEN'"));
        assertEquals(0, filtered(OTHER, "PENDING_RELEASE").required("total").asInt());
    }

    @Test
    void oldReleaseProtectsLaterOccupation() throws Exception {
        long other = register("replacement");
        advance(other, "advance-replacement");
        var opened = db.queryForObject("SELECT opened_at FROM t_opening_seat", java.sql.Timestamp.class);
        var issued = issued("first");
        long id = issued.required("offerId").asLong();
        success(respond(reply(issued, "REJECT")));
        var view = success(detail(HR, id));
        var form = release(issued, view);
        for (var entry : Map.of("revoked", false, "responseId", 999999L, "occupationId", 999999L,
                "contentVersion", 2, "expectedVersion", 2, "evidence", " ").entrySet()) {
            var invalid = new HashMap<>(form);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(submit(HR, "/offer/confirmRelease", invalid));
        }
        rejected(submit(BACKUP, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        var receipt = success(submit(HR, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_offer_response WHERE released_at IS NOT NULL"));
        assertEquals(1, filtered(HR, "RELEASED").required("total").asInt());
        var next = success(issue(command("replacement", other, seat)));
        assertNotEquals(issued.required("occupationId"), next.required("occupationId"));
        assertEquals(receipt, success(submit(HR, "/offer/confirmRelease", form)));
        form.put("requestId", "late-release");
        rejected(submit(HR, "/offer/confirmRelease", form));
        form.put("occupationId", next.required("occupationId").asLong());
        rejected(submit(HR, "/offer/confirmRelease", form));
        assertEquals(1, count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NOT NULL"));
        assertEquals(next.required("occupationId").asLong(), db.queryForObject(
                "SELECT occupation_id FROM t_seat_occupation WHERE released_at IS NULL", Long.class).longValue());
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='OCCUPIED'"));
        assertEquals(opened, db.queryForObject("SELECT opened_at FROM t_opening_seat", java.sql.Timestamp.class));
    }

    @Test
    void reportRepeatedFill() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,315),(43007,316)");
        long replacement=register("second-fill");
        advance(replacement,"next-visit");
        var first=issued("original-fill");
        success(respond(reply(first,"REJECT")));
        success(submit(HR,"/offer/confirmRelease",release(first,success(detail(HR,first.get("offerId").asLong())))));
        var next=success(issue(command("next-fill",replacement,seat)));
        success(respond(reply(next,"ACCEPT")));
        // Reproduce historical acceptance followed by release in a disposable reporting fixture.
        db.update("UPDATE t_opening_seat SET opened_at='2025-01-01 00:00+08'");
        db.update("UPDATE t_seat_occupation SET occupied_at='2025-01-05 00:00+08',released_at='2025-01-10 00:00+08' WHERE released_at IS NOT NULL");
        db.update("UPDATE t_offer_response SET decision='ACCEPT',released_at=NULL,responded_at='2025-01-08 00:00+08' WHERE decision='REJECT'");
        db.update("UPDATE t_offer_response SET responded_at='2025-01-12 00:00+08' WHERE offer_id=?",next.get("offerId").asLong());
        db.update("UPDATE t_onboarding SET actual_date='2025-01-15',verified_at='2025-01-16 00:00+08',verified_by=?",HR);
        var q=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        var fills=success(submit(HR,"/application/report/detail",q)).required("fills");
        assertEquals(2,fills.size());
        assertEquals(7,fills.get(0).get("days").asInt());
        assertEquals(11,fills.get(1).get("days").asInt());
        assertEquals(fills.get(0).get("seat"),fills.get(1).get("seat"));
        for(int day:List.of(15,16)) {
            var date="2025-01-"+day;
            var filter=Map.of("company",company,"openings",List.of(opening),"start",date,"end",date);
            assertEquals(day==15?1:0,success(submit(HR,"/application/report/query",filter)).get("result").get("arrivals").asInt());
        }
    }

    @Test
    void referralReward() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,308)");
        var approval=bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        approval.setFields(List.of("SALARY","CONTACT"));
        db.update("UPDATE t_recruiting_assignment SET fields='CONTACT,SALARY' WHERE assignment_id=?",backupAssignment);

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
        long id=db.queryForObject("""
            INSERT INTO t_referral(company_id,opening_id,publication_id,employee_id,request_id,name,email,
                application_id,status,verified_at,verified_by,protected_until,evidence)
            VALUES(?,?,?,41004,gen_random_uuid(),'Example','test@example.invalid',?,'CONFIRMED',now(),?,now()+interval '90 days','confirmed')
            RETURNING referral_id""",Long.class,company,opening,pub,application,HR);
        db.update("INSERT INTO t_referral_decision VALUES(?,1,?,false,'first',?,now())",application,id,HR);
        var form=new HashMap<String,Object>(Map.of("id",id,"version",1,"action","ELIGIBLE","amount",100,"currency","CNY","receipt","eligible"));
        String path="/application/referral/reward";
        rejected(submit(BACKUP,path,form));
        var issue=issued("reward");
        success(respond(reply(issue,"ACCEPT")));
        success(submit(HR,"/offer/confirmArrival",arrival(issue,success(detail(HR,issue.required("offerId").asLong())))));
        denied(submit(HR,path,form));
        for(String action:List.of("ELIGIBLE","PAID","REVERSED")) {
            form.put("action",action);
            form.put("receipt","receipt-"+action);
            var replies = concurrently(() -> submit(BACKUP,path,form), () -> submit(BACKUP,path,form));
            success(replies.get(0));
            success(replies.get(1));
        }
        assertEquals(3,count("SELECT count(*) FROM t_referral_reward"));
    }

    @Test
    void arrivalRequiresAcceptedVersionAndAuthority() throws Exception {
        var issued = issued("arrival");
        var early = action(issued, 2, "early-arrival");
        early.put("onboardingId", 1);
        early.put("actualDate", "2025-03-15");
        rejected(submit(HR, "/offer/confirmArrival", early));
        success(respond(reply(issued, "ACCEPT")));
        var view = success(detail(HR, issued.required("offerId").asLong()));
        assertTrue(view.required("canConfirmArrival").asBoolean());
        var command = arrival(issued, view);
        for (var entry : Map.of("actualDate", "2099-01-01", "onboardingId", 999999L,
                "occupationId", 999999L, "verifiedAt", "2025-01-02T00:00:00Z", "evidence", " ").entrySet()) {
            var invalid = new HashMap<>(command);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(submit(HR, "/offer/confirmArrival", invalid));
        }
        rejected(submit(BACKUP, "/offer/confirmArrival", command));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_ARRIVAL")).sorted().toList();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong()));
        denied(submit(HR, "/offer/confirmArrival", command));
        responseFacts(true);
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().sorted().toList()), owner.required("assignmentId").asLong()));
        var receipt = success(submit(HR, "/offer/confirmArrival", command));
        assertEquals(receipt, success(submit(HR, "/offer/confirmArrival", command)));
        command.put("requestId", "other-arrival");
        rejected(submit(HR, "/offer/confirmArrival", command));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'"));
        assertEquals(1, count("SELECT count(*) FROM t_application WHERE stage='ARRIVED'"));
        assertEquals(1, filtered(HR, "ARRIVED").required("total").asInt());
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,315),(43007,316)");
        db.update("UPDATE t_opening_seat SET opened_at='2025-01-01 00:00+08'");
        db.update("UPDATE t_offer_response SET responded_at='2025-01-08 00:00+08'");
        db.update("UPDATE t_onboarding SET actual_date='2025-01-15',verified_at='2025-01-16 00:00+08'");
        var q=Map.of("company",company,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        var stats=success(submit(HR,"/application/report/query",q)).required("result");
        assertEquals(1,stats.required("arrivals").asInt());
        assertEquals(1,stats.required("fills").asInt());
        assertEquals(6,stats.required("averageAcceptDays").asInt());
        var cycle=success(submit(HR,"/application/report/detail",q)).required("fills").get(0);
        assertEquals("2025-01-15",cycle.required("arrived").asText());
        assertTrue(cycle.hasNonNull("verified"));
        assertEquals(1, count("SELECT count(*) FROM t_offer WHERE status='ACCEPTED'"));
    }

    private JsonNode issueWithPlan(String date) throws Exception {
        allowIssue();
        var body = draft("dated");
        if (date == null) body.remove("agreedDate");
        else body.put("agreedDate", date);
        long id = success(save(body)).required("offerId").asLong();
        return success(issue(Map.of("offerId", id, "expectedVersion", 1, "contentVersion", 1,
                "ruleVersion", "v1", "requestId", "dated-issue")));
    }

    @Test
    void plannedAndActualDatesRemainIndependent() throws Exception {
        assertEquals(1, db.update("UPDATE t_opening_seat SET target_date=DATE '2025-03-10' WHERE seat_id=?", seat));
        var issued = issueWithPlan("2025-03-12");
        long id = issued.required("offerId").asLong();
        assertEquals(1, db.update("UPDATE t_offer_issue SET issued_at=TIMESTAMPTZ '2025-03-10 00:00:00+00'"));
        assertEquals(1, db.update("UPDATE t_seat_occupation SET occupied_at=TIMESTAMPTZ '2025-03-10 00:00:00+00'"));
        assertEquals(1, db.update("UPDATE t_offer_dispatch SET issued_at=TIMESTAMPTZ '2025-03-10 00:00:00+00'"));
        var request = reply(issued, "ACCEPT");
        var missingSeq = new HashMap<>(request);
        missingSeq.remove("issueSeq");
        rejected(respond(missingSeq));
        assertEquals(0,count("SELECT count(*) FROM t_offer_response"));
        request.put("respondedAt", "2025-03-10T16:30:00Z");
        success(respond(request));
        var view = success(detail(HR, id));
        assertEquals("2025-03-12", view.required("plannedDate").asText());
        assertFalse(view.hasNonNull("actualDate"));
        assertEquals(1, filtered(HR, "PENDING_ARRIVAL").required("total").asInt());
        responseFacts(true);
        var arrival = arrival(issued, view);
        arrival.put("actualDate", "2025-03-10");
        rejected(submit(HR, "/offer/confirmArrival", arrival));
        arrival.put("actualDate", "2025-03-15");
        success(submit(HR, "/offer/confirmArrival", arrival));
        assertEquals(1, count("""
                SELECT count(*) FROM t_opening_period p JOIN t_onboarding n ON p.full_fact_id=n.onboarding_id
                WHERE n.actual_date=DATE '2025-03-15' AND n.verified_at=p.full_notified_at
                  AND p.full_notice_status='PENDING'
                """));
        var verified = success(detail(HR, id));
        assertEquals("2025-03-15", verified.required("actualDate").asText());
        assertEquals("2025-03-12", verified.required("plannedDate").asText());
        assertTrue(verified.hasNonNull("verifiedAt"));
        // Replay a fixed historical verification near midnight in two display zones.
        assertEquals(1, db.update("UPDATE t_onboarding SET verified_at=TIMESTAMPTZ '2025-03-16 00:30:00+08'"));
        var history = success(detail(HR, id));
        var time = Instant.parse(history.required("verifiedAt").asText());
        assertEquals("2025-03-16", time.atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        assertEquals("2025-03-15", time.atZone(java.time.ZoneOffset.UTC).toLocalDate().toString());
        assertEquals("2025-03-15", history.required("actualDate").asText());
        assertEquals("2025-03-12", history.required("plannedDate").asText());
        assertTrue(verified.hasNonNull("verifiedAt"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE target_date=DATE '2025-03-10'"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_onboarding WHERE planned_date=DATE '2025-03-12'
                  AND actual_date=DATE '2025-03-15' AND (verified_at AT TIME ZONE 'Asia/Shanghai')::date > actual_date
                """));
    }

    @Test
    void arrivalRollbackAndMissingPlan() throws Exception {
        var issued = issueWithPlan(null);
        success(respond(reply(issued, "ACCEPT")));
        var view = success(detail(HR, issued.required("offerId").asLong()));
        assertFalse(view.hasNonNull("plannedDate"));
        var form = arrival(issued, view);
        db.execute("ALTER TABLE t_offer_action ADD CONSTRAINT fixture_no_arrival CHECK (request_id <> 'arrival')");
        try {
            var error = audited(HR, post("/offer/confirmArrival").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(form)), "DataIntegrityViolationException",
                    AMOUNT, "Fixture verification", "fixture_no_arrival");
            rejected(error);
            assertFalse(error.toString().contains("Fixture verification"));
            assertFalse(error.toString().contains("fixture_no_arrival"));
            responseFacts(true);
            assertEquals(1, count("SELECT count(*) FROM t_onboarding WHERE planned_date IS NULL"
                    + " AND actual_date IS NULL AND verified_at IS NULL"));
            assertEquals(0, count("SELECT count(*) FROM t_offer_action WHERE request_id='arrival'"));
            assertEquals(1, count("SELECT count(*) FROM t_offer WHERE status='ACCEPTED' AND version=3"));
        } finally {
            db.execute("ALTER TABLE t_offer_action DROP CONSTRAINT fixture_no_arrival");
        }
        success(submit(HR, "/offer/confirmArrival", form));
        assertEquals(1, count("SELECT count(*) FROM t_onboarding WHERE planned_date IS NULL"
                + " AND actual_date IS NOT NULL AND verified_at IS NOT NULL"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'"));
    }
}
