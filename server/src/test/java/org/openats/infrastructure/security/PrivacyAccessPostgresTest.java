package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.StaffSessions;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Synthetic only. MVC controls, current grants and committed facts are tested separately. */
class PrivacyAccessPostgresTest extends PrivacyPostgresFixture {
    @Test
    void authorityAndHandoff() throws Exception {
        var find = Map.of("companyId",company,"departmentId",WEST,"target","APPLICATION","id",application);
        assertEquals(1,success(call(HR,"/privacy/targets",find)).size());
        denied(call(ADMIN,"/privacy/targets",find));
        var input = registration("CORRECT");
        input.remove("applicationId");
        input.remove("basis");
        var row = success(call(HR,"/privacy/register",input));
        assertEquals("VERIFY",row.required("status").asText());
        assertEquals(row,success(call(HR,"/privacy/register",input)));
        assertFalse(query(HR).toString().contains("person@example.invalid"));
        var verify = next(row);
        verify.put("channel","IN_PERSON");
        verify.put("applicationId",application);
        row = success(call(HR,"/privacy/verify",verify));
        assertEquals("UNASSIGNED",row.required("status").asText());
        var assigned = assign(row);
        var review = next(assigned);
        review.put("decision","APPROVE");
        for (long actor : new long[]{ADMIN,HR,OTHER}) denied(call(actor,"/privacy/review",review));
        assertEquals(3,count("SELECT count(*) FROM t_privacy_event"));
        approved.setPrivacyEmployeeIds(List.of(OTHER));
        denied(call(BACKUP,"/privacy/review",review));
        denied(call(BACKUP,"/privacy/query",Map.of("companyId",company)));
        assignment = special(OTHER,SPECIAL);
        var reassigned = next(assigned);
        reassigned.put("assignmentId",assignment);
        var revised = success(call(OTHER,"/privacy/assign",reassigned));
        var decision = next(revised);
        decision.put("decision","APPROVE");
        var ready = success(call(OTHER,"/privacy/review",decision));
        var correction = next(ready);
        correction.put("email","verified@example.invalid");
        var other = new HashMap<>(correction);
        other.put("commandId",UUID.randomUUID().toString());
        var results = concurrently(() -> call(OTHER,"/privacy/execute",correction),
                                   () -> call(OTHER,"/privacy/execute",other));
        assertEquals(1,results.stream().filter(r -> r.path("code").asInt()==0).count());
        assertEquals(1,count("SELECT count(*) FROM t_application_supplement"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE email='person@example.invalid'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE email='verified@example.invalid'"));
    }
    @Test
    void offlineConsentAndStaleEvent() throws Exception {
        var request = registration("CONSENT");
        request.put("purpose","INTERVIEW_CONTACT");
        var ready = approve(assign(success(call(HR,"/privacy/register",request))));
        var command = next(ready);
        command.put("notice","INTERVIEW-1");
        command.put("expectedEvent",0);
        assertEquals("DONE",success(call(BACKUP,"/privacy/execute",command)).path("status").asText());
        assertEquals(0,count("SELECT count(*) FROM t_portal_access"));
        long event=db.queryForObject("SELECT event_id FROM t_portal_event WHERE source='OFFLINE' AND action='GRANT'",Long.class);
        request.put("type","WITHDRAW");
        request.put("commandId",UUID.randomUUID().toString());
        ready = approve(assign(success(call(HR,"/privacy/register",request))));
        command = next(ready);
        command.put("notice","INTERVIEW-1");
        command.put("expectedEvent",0);
        assertNotEquals(0,call(BACKUP,"/privacy/execute",command).path("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_portal_event"));
        command.put("expectedEvent",event);
        success(call(BACKUP,"/privacy/execute",command));
        assertEquals(1,count("SELECT count(*) FROM t_portal_event WHERE action='REVOKE'"));
    }

    @Test
    void copyDelivery() throws Exception {
        var row = assign(success(call(HR,"/privacy/register",registration("COPY"))));
        var decision = next(row);
        decision.put("decision","APPROVE");
        decision.put("recipient","PERSON-A");
        decision.put("availableUntil",Instant.now().plusSeconds(900).toString());
        row = success(call(BACKUP,"/privacy/review",decision));
        var ready = success(call(BACKUP,"/privacy/execute",next(row)));
        var deliver = next(ready);
        deliver.put("recipient","PERSON-B");
        denied(call(BACKUP,"/privacy/download",deliver));
        deliver.put("recipient","PERSON-A");
        denied(call(HR,"/privacy/download",deliver));
        var delivered = success(call(BACKUP,"/privacy/download",deliver));
        assertTrue(delivered.toString().contains("Synthetic original"));
        for (String hidden : List.of("private_note","submitted_by","assignment_id","reference_hash","evidence_ref","CASE-1")) {
            assertFalse(delivered.toString().contains(hidden));
        }
        assertNotEquals(0,call(BACKUP,"/privacy/download",deliver).path("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='DOWNLOAD'"));
    }

    @Test
    void retentionAndRestore() throws Exception {
        var grant = grant(company,"policy");
        grant.remove("departmentId");
        grant.put("roleCode","R03");
        grant.put("employeeId",BACKUP);
        grant.put("actions",List.of("PRIVACY_POLICY"));
        success(send(MANAGER,"grant",grant));
        var rule = body();
        rule.putAll(Map.of("purpose","APPLICATION","outcome","ACTIVE","anchor","ACCEPTED","days",0,
                "recoveryDays",3,"version",0,"enabled",true));
        denied(call(HR,"/privacy/policy",rule));
        success(call(BACKUP,"/privacy/policy",rule));
        success(call(BACKUP,"/privacy/policy",rule));
        assertEquals(1,count("SELECT count(*) FROM t_retention_rule"));
        var next = approve(assign(success(call(HR,"/privacy/register",registration("ERASE")))));
        var execute = next(next);
        execute.put("recheckAt",Instant.now().plusSeconds(90).toString());
        var review = success(call(BACKUP,"/privacy/execute",execute));
        assertEquals("RECHECK",review.required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE privacy_state='RESTRICTED' AND terminal_at IS NULL"));
        assertEquals(0,count("SELECT count(*) FROM t_resume WHERE privacy_state='ERASED'"));
        next = approve(assign(success(call(HR,"/privacy/register",registration("RESTORE")))));
        success(call(BACKUP,"/privacy/execute",next(next)));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE privacy_state='ACTIVE'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE privacy_state='ACTIVE'"));
    }

    @Test
    void permanentErasureWithRetryAndIndependentAssets() throws Exception {
        db.execute("""
            BEGIN;
            UPDATE t_stage_visit SET exited_at=now() WHERE exited_at IS NULL;
            UPDATE t_application SET terminal_at=now(),terminal_recorded_at=now(),stage='WITHDRAWN';
            INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
                SELECT 'asset-1',company_id,opening_id,assignment_id,created_by,'proof.pdf',decode('0102','hex'),'synthetic'
                FROM t_application;
            UPDATE t_resume SET asset_id='asset-1';
            INSERT INTO t_team_item(company_id,opening_id,application_id,owner_assignment_id,actor_id,
                assignment_id,target_id,target_assignment_id,kind,body,request_id,digest)
            SELECT a.company_id,a.opening_id,a.application_id,o.owner_assignment_id,o.owner_employee_id,
                o.owner_assignment_id,o.owner_employee_id,o.owner_assignment_id,'COMMENT','limited','fixture','proof'
            FROM t_application a JOIN t_opening o USING(company_id,opening_id);
            INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
                SELECT 'asset-2',company_id,opening_id,assignment_id,created_by,'proof.pdf',decode('0102','hex'),'other'
                FROM t_application;
            CREATE FUNCTION fail_one_erase() RETURNS trigger LANGUAGE plpgsql AS $$
                BEGIN RAISE EXCEPTION 'fixture failure'; END $$;
            CREATE TRIGGER hold_original BEFORE DELETE ON t_resume_asset FOR EACH ROW EXECUTE FUNCTION fail_one_erase();
            COMMIT;
            """);
        try {
            var grant = grant(company,"policy");
            grant.remove("departmentId");
            grant.put("roleCode","R03");
            grant.put("employeeId",BACKUP);
            grant.put("actions",List.of("PRIVACY_POLICY"));
            success(send(MANAGER,"grant",grant));
            var rule = body();
            rule.putAll(Map.of("purpose","APPLICATION","outcome","ENDED","anchor","TERMINAL","days",0,
                    "recoveryDays",0,"version",0,"enabled",true));
            success(call(BACKUP,"/privacy/policy",rule));
            var row = approve(assign(success(call(HR,"/privacy/register",registration("ERASE")))));
            var execute = next(row);
            execute.put("recheckAt",Instant.now().plusSeconds(90).toString());
            row = success(call(BACKUP,"/privacy/execute",execute));
            assertEquals("RECHECK",row.required("status").asText());
            execute = next(approve(row));
            execute.put("recheckAt",Instant.now().plusSeconds(90).toString());
            execute.put("permanent",true);
            row = success(call(BACKUP,"/privacy/execute",execute));
            assertEquals("RECHECK",row.required("status").asText());
            assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE result='FAILED'"));
            assertEquals(2,count("SELECT count(*) FROM t_resume_asset"));
            assertEquals(1,count("SELECT count(*) FROM t_team_item WHERE body='limited'"));
            db.execute("DROP TRIGGER hold_original ON t_resume_asset");
            execute = next(approve(row));
            execute.put("permanent",true);
            row = success(call(BACKUP,"/privacy/execute",execute));
            assertEquals("DONE",row.required("status").asText());
            assertEquals(1,count("SELECT count(*) FROM t_resume WHERE name IS NULL AND email IS NULL AND privacy_state='ERASED'"));
            assertEquals(1,count("SELECT count(*) FROM t_application WHERE stage='WITHDRAWN' AND privacy_state='ERASED'"));
            assertEquals(0,count("SELECT count(*) FROM t_team_item"));
            assertEquals(1,count("SELECT count(*) FROM t_resume_asset WHERE asset_id='asset-2' AND pdf=decode('0102','hex')"));
            assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='PERMANENT'"));
            db.update("INSERT INTO t_role_menu(role_id,menu_id) SELECT 43701,n FROM generate_series(315,317) n");
            var query=Map.of("company",company,"department",WEST,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
            assertEquals(1,success(call(HR,"/application/report/query",query)).required("result").required("applications").asInt());
            assertEquals(0,success(call(HR,"/application/report/detail",query)).required("lines").size());
            denied(perform(HR,org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/"+application)));
            denied(call(HR,"/privacy/register",registration("RESTORE")));
        } finally {
            db.execute("DROP TRIGGER IF EXISTS hold_original ON t_resume_asset");
            db.execute("DROP FUNCTION fail_one_erase()");
        }
    }

    @Test
    void workflowVisibilityAndDenials() throws Exception {
        var input=registration("COPY");
        input.put("departmentId",EAST);
        denied(call(HR,"/privacy/register",input));
        input.put("departmentId",WEST);
        input.put("candidateId",1);
        denied(call(HR,"/privacy/register",input));
        assertEquals(0,count("SELECT count(*) FROM t_privacy_request"));
        var row=assign(success(call(HR,"/privacy/register",registration("COPY"))));
        db.execute("UPDATE t_privacy_request SET due_at=now()-interval '1 hour'");
        var work=Map.of("companyId",company,"scope","MINE","kind","PRIVACY","pageNum",1,"pageSize",10);
        assertEquals(0,success(call(HR,"/workbench/queryPage",work)).path("total").asInt());
        var page=success(call(BACKUP,"/workbench/queryPage",work));
        assertEquals(1,page.required("counts").required("overdue").asInt());
        assertEquals(1,page.required("calendar").size());
        assertFalse(page.toString().contains("Fictional"));
        var decision=next(row);
        decision.put("decision","SUPPLEMENT");
        row=success(call(BACKUP,"/privacy/review",decision));
        assertEquals("VERIFY",row.required("status").asText());
        var rejection=next(row);
        rejection.put("channel","PHONE");
        rejection.put("rejected",true);
        assertEquals("DENIED",success(call(HR,"/privacy/verify",rejection)).required("status").asText());
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='DOWNLOAD'"));
    }

    @Test
    void scopedConsentAcrossChannels() throws Exception {
        db.update("""
           INSERT INTO t_portal_access(company_id,application_id,reference_hash,session_hash,email,verified_at,session_until)
           VALUES (?, ?,repeat('a',64), encode(sha256(convert_to('verified-fixture','UTF8')),'hex'),
             'person@example.invalid',now(),now()+interval '1 hour')
           """,company,application);
        var original = Map.of("purpose","TALENT","noticeVersion","TALENT-1","granted",true,"expectedEvent",0);
        var create = post("/portal/consent").header("X-Portal-Session","verified-fixture")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(original));
        long event = success(json.readTree(mvc.perform(create).andReturn().getResponse().getContentAsByteArray()))
                .required("history").required(0).required("eventId").asLong();
        var withdrawal = registration("WITHDRAW");
        withdrawal.put("purpose","TALENT");
        var approved = approve(assign(success(call(HR,"/privacy/register",withdrawal))));
        var change = next(approved);
        change.put("notice","TALENT-1");
        change.put("expectedEvent",event);
        success(call(BACKUP,"/privacy/execute",change));
        var stale = post("/portal/consent").header("X-Portal-Session","verified-fixture")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of(
                        "purpose","TALENT","noticeVersion","TALENT-1","granted",true,"expectedEvent",event)));
        assertNotEquals(0,json.readTree(mvc.perform(stale).andReturn().getResponse().getContentAsByteArray()).required("code").asInt());
        assertEquals(2,count("SELECT count(*) FROM t_portal_event WHERE purpose='TALENT'"));
        assertEquals(1,count("SELECT count(*) FROM t_portal_event WHERE access_id IS NULL AND action='REVOKE'"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE terminal_at IS NULL"));
    }

    @Test
    void expiredCopyCannotBeClaimedOrReplayed() throws Exception {
        var row = assign(success(call(HR,"/privacy/register",registration("COPY"))));
        var decision = next(row);
        decision.put("decision","APPROVE");
        decision.put("recipient","PERSON-A");
        decision.put("availableUntil",Instant.now().plusSeconds(900).toString());
        row = success(call(BACKUP,"/privacy/review",decision));
        var ready = success(call(BACKUP,"/privacy/execute",next(row)));
        var deliver = next(ready);
        deliver.put("recipient","PERSON-A");
        db.execute("UPDATE t_privacy_request SET available_until=clock_timestamp()");
        denied(call(BACKUP,"/privacy/download",deliver));
        var expiration = bean(org.openats.modules.application.service.PrivacyDataService.class);
        expiration.expireCopies();
        expiration.expireCopies();
        assertNotEquals(0,call(BACKUP,"/privacy/download",deliver).path("code").asInt());
        assertEquals(1,count("SELECT count(*) FROM t_privacy_request WHERE copy_digest IS NULL AND recipient_ref IS NULL AND status='RECHECK'"));
        assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='AUTO_EXPIRE'"));
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='DOWNLOAD'"));
    }

    @Test
    void sharedAccountLosesOnlyOneApplication() throws Exception {
        var otherOpening = success(call(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,
                "title","Another","location","West","ownerEmployeeId",HR,"seatCount",1,"requestId","second"))).required("openingId").asLong();
        long other = db.queryForObject("""
            WITH asset AS (
                INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
                SELECT 'second',company_id,?,assignment_id,created_by,'other.pdf',decode('010203','hex'),'other original'
                FROM t_application WHERE application_id=? RETURNING asset_id
            ), material AS (
                INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,resume_text,created_by,asset_id)
                SELECT company_id,candidate_id,2,'Another application','alternate@example.invalid','Second only',created_by,asset_id
                FROM t_application CROSS JOIN asset WHERE application_id=? RETURNING resume_id
            ), added AS (
                INSERT INTO t_application(company_id,opening_id,candidate_id,resume_id,source_code,source_name,applied_date,
                                          precision,evidence_ref,created_by,assignment_id)
                SELECT a.company_id,?,a.candidate_id,m.resume_id,a.source_code,a.source_name,a.applied_date,a.precision,
                       'OTHER',a.created_by,a.assignment_id FROM t_application a CROSS JOIN material m WHERE application_id=?
                RETURNING application_id,company_id,created_by,stage
            ) INSERT INTO t_stage_visit(company_id,application_id,entered_by,stage)
                SELECT company_id,application_id,created_by,stage FROM added RETURNING application_id
            """,Long.class,otherOpening,application,application,otherOpening,application);
        db.update("""
            INSERT INTO t_portal_account(email,verified_at,session_hash,session_until)
            VALUES ('person@example.invalid',now(),encode(sha256(convert_to('local-shared','UTF8')),'hex'),now()+interval '1 hour')
            """);
        db.update("""
            INSERT INTO t_portal_access(company_id,application_id,reference_hash,email,account_id,verified_at,session_hash,session_until)
              SELECT a.company_id,a.application_id,encode(sha256(convert_to('ref-'||a.application_id,'UTF8')),'hex'),p.email,p.account_id,now(),
                     encode(sha256(convert_to('single-'||a.application_id,'UTF8')),'hex'),now()+interval '1 hour'
              FROM t_application a CROSS JOIN t_portal_account p
            """);
        var oldAccess=db.queryForObject("SELECT access_id FROM t_portal_access WHERE application_id=?",Long.class,application);
        var otherAccess=db.queryForObject("SELECT access_id FROM t_portal_access WHERE application_id=?",Long.class,other);
        db.update("""
            UPDATE t_portal_access SET proof_hash=encode(sha256(convert_to('prior-proof','UTF8')),'hex'),
                proof_until=now()+interval '1 hour',pending_email='pending@example.invalid',
                new_proof_hash=encode(sha256(convert_to('new-proof','UTF8')),'hex') WHERE access_id=?
            """,oldAccess);
        db.update("""
            WITH ended AS (UPDATE t_application SET terminal_at=now(),terminal_recorded_at=now(),stage='WITHDRAWN'
                           WHERE application_id=? RETURNING application_id)
            UPDATE t_stage_visit SET exited_at=now() WHERE application_id IN (SELECT application_id FROM ended)
            """,application);
        assertEquals(2,success(portalRequest("account/mine","local-shared",Map.of())).size());
        policy("APPLICATION","ENDED",0);
        var row=run(registration("ERASE"));
        var erase=next(approve(row));
        erase.put("permanent",true);
        assertEquals("DONE",success(call(BACKUP,"/privacy/execute",erase)).required("status").asText());
        var mine=success(portalRequest("account/mine","local-shared",Map.of()));
        assertEquals(1,mine.size());
        assertEquals(other,mine.required(0).required("applicationId").asLong());
        int events=count("SELECT count(*) FROM t_portal_event");
        var sender=bean(org.springframework.mail.javamail.JavaMailSender.class);
        org.mockito.Mockito.reset(sender);
        var staleRef="ref-"+application;
        for (var attempt : List.of(
                portalRequest("account/open","local-shared",Map.of("id",oldAccess)),
                portalRequest("account/bind","local-shared",Map.of("reference",staleRef,"proof","prior-proof")),
                portalRequest("verify","",Map.of("reference",staleRef,"proof","prior-proof")),
                portalRequest("request","",Map.of("reference",staleRef)),
                portalRequest("change","single-"+application,Map.of("email","pending@example.invalid")),
                portalRequest("confirm","single-"+application,Map.of("oldProof","prior-proof","newProof","new-proof")))) {
            assertNotEquals(0,attempt.required("code").asInt());
            assertFalse(attempt.hasNonNull("data"));
        }
        assertEquals(events,count("SELECT count(*) FROM t_portal_event"));
        assertEquals(1,count("""
            SELECT count(*) FROM t_portal_access WHERE privacy_state='ERASED' AND email IS NULL
                AND num_nonnulls(proof_hash,proof_until,session_hash,session_until,pending_email,new_proof_hash,account_id)=0
            """));
        org.mockito.Mockito.verifyNoInteractions(sender);
        assertEquals(1,count("SELECT count(*) FROM t_portal_access WHERE session_hash IS NOT NULL AND account_id IS NOT NULL"));
        assertEquals(1,count("SELECT count(*) FROM t_portal_access WHERE session_hash IS NULL AND account_id IS NULL"));
        assertEquals(1,count("SELECT count(*) FROM t_resume_asset WHERE asset_id='second' AND pdf=decode('010203','hex')"));
        for (long id : new long[]{application,other}) {
            var profile = post("/portal/profile").header("X-Portal-Session","single-"+id)
                    .contentType(MediaType.APPLICATION_JSON).content("{}");
            var response=json.readTree(mvc.perform(profile).andReturn().getResponse().getContentAsByteArray());
            if (id==application) assertNotEquals(0,response.path("code").asInt());
            else assertEquals(other,success(response).required("applicationId").asLong());
        }
        String fresh=success(portalRequest("account/open","local-shared",Map.of("id",otherAccess))).asText();
        assertEquals(other,success(portalRequest("profile",fresh,Map.of())).required("applicationId").asLong());
    }

    private JsonNode portalRequest(String action,String session,Map<String,?> data) throws Exception {
        var request=post("/portal/"+action).header("X-Portal-Session",session)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(data));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    @Test
    void fragmentedAssignmentsNeverConferDownload() throws Exception {
        var review = special(BACKUP,List.of("PRIVACY_REVIEW","PRIVACY_EXECUTE"));
        special(BACKUP,List.of("PRIVACY_DOWNLOAD"));
        var row=success(call(HR,"/privacy/register",registration("COPY")));
        assignment=review;
        var assigned=assign(row);
        var decision=next(assigned);
        decision.putAll(Map.of("decision","APPROVE","recipient","PERSON-A","availableUntil",Instant.now().plusSeconds(900).toString()));
        var approved=success(call(BACKUP,"/privacy/review",decision));
        var ready=success(call(BACKUP,"/privacy/execute",next(approved)));
        var download=next(ready);
        download.put("recipient","PERSON-A");
        denied(call(BACKUP,"/privacy/download",download));
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='DOWNLOAD'"));
    }

    @Test
    void unverifiedRequestCanBeHandedOffWithoutChangingHistory() throws Exception {
        var input=registration("CORRECT");
        input.remove("basis");
        input.remove("applicationId");
        var waiting=success(call(HR,"/privacy/register",input));
        var transferred=assign(waiting);
        assertEquals("VERIFY",transferred.required("status").asText());
        var proof=next(transferred);
        proof.put("channel","IN_PERSON");
        proof.put("applicationId",application);
        denied(call(HR,"/privacy/verify",proof));
        assertEquals("UNASSIGNED",success(call(BACKUP,"/privacy/verify",proof)).required("status").asText());
        assertEquals(HR,db.queryForObject("SELECT registered_by FROM t_privacy_request",Long.class));
        assertEquals(BACKUP,db.queryForObject("SELECT actor_id FROM t_privacy_event WHERE operation='VERIFY'",Long.class));
    }

    private void policy(String purpose,String result,int days) throws Exception {
        var grant=grant(company,"policy-"+purpose);
        grant.remove("departmentId");
        grant.put("roleCode","R03");
        grant.put("employeeId",BACKUP);
        grant.put("actions",List.of("PRIVACY_POLICY"));
        success(send(MANAGER,"grant",grant));
        var rule=body();
        rule.putAll(Map.of("purpose",purpose,"outcome",result,"anchor","ACCEPTED","days",days,
                "recoveryDays",0,"version",0,"enabled",true));
        success(call(BACKUP,"/privacy/policy",rule));
    }

    private JsonNode run(Map<String,Object> registration) throws Exception {
        var row=approve(assign(success(call(HR,"/privacy/register",registration))));
        return success(call(BACKUP,"/privacy/execute",next(row)));
    }

    @Test
    void purposeOnlyErasureLeavesApplicationAndItsOriginal() throws Exception {
        policy("TALENT","ACTIVE",0);
        var grant=registration("CONSENT");
        grant.put("purpose","TALENT");
        var consent=approve(assign(success(call(HR,"/privacy/register",grant))));
        var choice=next(consent);
        choice.put("notice","TALENT-1");
        choice.put("expectedEvent",0);
        success(call(BACKUP,"/privacy/execute",choice));
        db.execute("""
            INSERT INTO t_talent_member(company_id,owner_id,application_id,candidate_id,resume_id,consent_id,category,tags)
            SELECT a.company_id,a.created_by,a.application_id,a.candidate_id,a.resume_id,e.event_id,'Private','Restricted'
            FROM t_application a JOIN t_portal_event e USING(company_id,application_id)
            """);
        var request=registration("ERASE");
        request.put("purpose","TALENT");
        var restricted=run(request);
        assertEquals("RECHECK",restricted.required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_talent_member WHERE revoked_at IS NOT NULL"));
        var clear=next(approve(restricted));
        clear.put("permanent",true);
        assertEquals("DONE",success(call(BACKUP,"/privacy/execute",clear)).required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_talent_member WHERE tags='' AND category='ERASED'"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE privacy_state='ACTIVE'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE resume_text='Synthetic original'"));
    }

    @Test
    void profileDoesNotAuthorizeErasingOtherApplications() throws Exception {
        db.execute("BEGIN;UPDATE t_stage_visit SET exited_at=now();UPDATE t_application SET terminal_at=now(),terminal_recorded_at=now(),stage='WITHDRAWN';COMMIT;");
        policy("APPLICATION","ENDED",0);
        var profile=registration("ERASE");
        profile.remove("applicationId");
        profile.put("candidateId",db.queryForObject("SELECT candidate_id FROM t_candidate",Long.class));
        var waiting=run(profile);
        assertEquals(1,count("SELECT count(*) FROM t_candidate WHERE privacy_state='RESTRICTED'"));
        var erase=next(approve(waiting));
        erase.put("permanent",true);
        assertEquals("DONE",success(call(BACKUP,"/privacy/execute",erase)).required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_candidate WHERE privacy_state='ERASED' AND email IS NULL"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE privacy_state='ACTIVE'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE resume_text='Synthetic original'"));
    }

    @Test
    void retentionClockBoundary() throws Exception {
        policy("APPLICATION","ACTIVE",3);
        var mapper=bean(org.openats.modules.application.mapper.PrivacyDataMapper.class);
        Instant start=db.queryForObject("SELECT accepted_at FROM t_application",java.sql.Timestamp.class).toInstant();
        Instant expiry=start.plusSeconds(3*86400);
        assertEquals(0,mapper.due(company,expiry.minusNanos(1000)).size());
        assertEquals(1,mapper.due(company,expiry).size());
        assertEquals(1,mapper.due(company,expiry.plusNanos(1000)).size());
        db.execute("UPDATE t_application SET accepted_at=now()-interval '3 days'");
        assertEquals(1,query(BACKUP).required("due").size());
        assertEquals(0,query(HR).required("due").size());
        assertEquals(0,count("SELECT count(*) FROM t_privacy_request"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE privacy_state='ACTIVE'"));
    }

    @Test
    void purposeAndProfileRestorationAreIndependent() throws Exception {
        for (String purpose : List.of("APPLICATION","INTERVIEW_CONTACT")) {
            var assignment = grant(company,"allow-"+purpose);
            assignment.remove("departmentId");
            assignment.put("roleCode","R03");
            assignment.put("employeeId",BACKUP);
            assignment.put("actions",List.of("PRIVACY_POLICY"));
            success(send(MANAGER,"grant",assignment));
            var rule=body();
            rule.putAll(Map.of("purpose",purpose,"outcome","ACTIVE","anchor","ACCEPTED",
                    "days",3,"recoveryDays",2,"version",0,"enabled",true));
            success(call(BACKUP,"/privacy/policy",rule));
        }
        var contact=registration("RESTRICT");
        contact.put("purpose","INTERVIEW_CONTACT");
        run(contact);
        var subject=registration("RESTRICT");
        subject.remove("applicationId");
        subject.put("candidateId",db.queryForObject("SELECT candidate_id FROM t_candidate",Long.class));
        run(subject);
        assertEquals(1,count("SELECT count(*) FROM t_candidate WHERE privacy_state='RESTRICTED'"));
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE privacy_state='ACTIVE'"));
        contact.put("type","RESTORE");
        contact.put("commandId",UUID.randomUUID().toString());
        assertEquals("DONE",run(contact).required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_candidate WHERE privacy_state='RESTRICTED'"));
        subject.put("type","RESTORE");
        subject.put("commandId",UUID.randomUUID().toString());
        assertEquals("DONE",run(subject).required("status").asText());
        assertEquals(1,count("SELECT count(*) FROM t_candidate WHERE privacy_state='ACTIVE'"));
        assertEquals(0,count("SELECT count(*) FROM t_portal_event WHERE action='GRANT'"));
    }

    @Test
    void disabledPurposeCreatesNeitherConsentNorRequest() throws Exception {
        for (String type : List.of("CONSENT","WITHDRAW","ERASE")) {
            var request=registration(type);
            request.put("purpose","THIRD_PARTY");
            denied(call(HR,"/privacy/register",request));
        }
        assertEquals(0,count("SELECT count(*) FROM t_privacy_request"));
        assertEquals(0,count("SELECT count(*) FROM t_portal_event"));
    }

    @Test
    void pausedApplicationKeepsIndependentPrivacyDeadlinesAndMessages() throws Exception {
        db.execute("""
            INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,created_assignment_id,
                reason_code,resume_condition,review_date,handler_assignment_id)
            SELECT a.company_id,a.application_id,v.visit_id,a.created_by,a.assignment_id,
                'PERSONAL','Waiting',current_date+7,a.assignment_id FROM t_application a JOIN t_stage_visit v USING(application_id)
            WHERE v.exited_at IS NULL
            """);
        var row=assign(success(call(HR,"/privacy/register",registration("COPY"))));
        String key="PRIVACY-"+row.required("id").asLong()+"-"+row.required("version").asLong();
        Instant due=Instant.parse("2025-02-01T15:59:59Z");
        db.update("UPDATE t_privacy_request SET due_at=? WHERE request_id=?",java.sql.Timestamp.from(due),row.required("id").asLong());
        var scanner=bean(org.openats.modules.workbench.service.ReminderService.class);
        scanner.scan(due.minusSeconds(1));
        assertEquals(0,count("SELECT count(*) FROM t_message WHERE work_company_id IS NOT NULL"));
        scanner.scan(due);
        scanner.scan(due);
        scanner.scan(due.plusSeconds(2));
        assertEquals(2,db.queryForObject("""
            SELECT count(DISTINCT reminder_day) FROM t_message WHERE work_company_id=? AND receiver_user_id=? AND data_id=?
            """,Integer.class,company,BACKUP,key));
        for (String scope : List.of("MINE","TEAM")) {
            var input=new HashMap<String,Object>(Map.of("companyId",company,"scope",scope,"kind","PRIVACY","pageNum",1,"pageSize",10,
                    "from",due.toString(),"to",due.plusSeconds(2).toString(),"keyword","#"+row.required("id").asLong()));
            var page=success(call(BACKUP,"/workbench/queryPage",input));
            assertEquals(1,page.required("total").asInt());
            assertEquals(1,page.required("counts").required("overdue").asInt());
            assertEquals(key,page.required("calendar").required(0).required("itemKey").asText());
            assertEquals(key,page.required("list").required(0).required("itemKey").asText());
            assertFalse(page.toString().contains("person@example.invalid"));
            input.put("keyword","unrelated");
            var empty=success(call(BACKUP,"/workbench/queryPage",input));
            assertEquals(0,empty.required("total").asInt());
            assertEquals(0,empty.required("counts").required("overdue").asInt());
            assertTrue(empty.required("calendar").isEmpty());
        }
        var inbox=Map.of("pageNum",1,"pageSize",20,"personal",true);
        assertEquals(2,success(call(BACKUP,"/support/message/queryMyMessage",inbox)).required("list").size());
        assertEquals(0,success(call(HR,"/support/message/queryMyMessage",inbox)).required("list").size());
        approved.setPrivacyEmployeeIds(List.of());
        assertEquals(0,success(call(BACKUP,"/support/message/queryMyMessage",inbox)).required("list").size());
        assertEquals(1,count("SELECT count(*) FROM t_stage_pause WHERE ended_at IS NULL"));
    }

    @Test
    void departureRevokesEveryDeviceBeforeCopyDeliveryAndRequiresHandoff() throws Exception {
        approved.setPrivacyEmployeeIds(List.of(BACKUP,OTHER));
        long replacement=special(OTHER,SPECIAL);
        var assigned=assign(success(call(HR,"/privacy/register",registration("COPY"))));
        var decision=next(assigned);
        decision.putAll(Map.of("decision","APPROVE","recipient","PERSON-A","availableUntil",Instant.now().plusSeconds(900).toString()));
        var approvedCopy=success(call(BACKUP,"/privacy/review",decision));
        var ready=success(call(BACKUP,"/privacy/execute",next(approvedCopy)));
        var before=next(ready);
        before.put("recipient","PERSON-A");
        var sessions=bean(StaffSessions.class);
        var phone=sessions.issue(BACKUP,LoginDeviceEnum.ANDROID);
        var tablet=sessions.issue(BACKUP,LoginDeviceEnum.APPLE);
        var other=sessions.issue(OTHER,LoginDeviceEnum.H5);
        try {
            assertEquals(BACKUP,sessions.authenticate(phone));
            assertEquals(BACKUP,sessions.authenticate(tablet));
            success(perform(ADMIN,org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/employee/update/disabled/"+BACKUP)));
            for (String token : List.of(phone,tablet)) {
                assertThrows(BadCredentialsException.class,() -> sessions.authenticate(token));
                var stale=post("/privacy/download").header("Authorization","Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(before));
                var reply=mvc.perform(stale).andReturn().getResponse();
                assertNotEquals(0,json.readTree(reply.getContentAsByteArray()).required("code").asInt());
                assertFalse(reply.getContentAsString().contains("Synthetic original"));
            }
            assertEquals(OTHER,sessions.authenticate(other));
            assertEquals("UNASSIGNED",query(OTHER).required("items").required(0).required("receipt").required("status").asText());
            denied(call(OTHER,"/privacy/download",before));
            var handoff=next(ready);
            handoff.put("assignmentId",replacement);
            var changed=success(call(OTHER,"/privacy/assign",handoff));
            assertEquals("REVIEW",changed.required("status").asText());
            assertEquals(1,count("SELECT count(*) FROM t_privacy_request WHERE copy_digest IS NULL AND recipient_ref IS NULL"));
            assertEquals(BACKUP,db.queryForObject("SELECT actor_id FROM t_privacy_event WHERE operation='EXECUTE'",Long.class));
            assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='DOWNLOAD'"));
            assertNotEquals(0,call(OTHER,"/privacy/download",before).required("code").asInt());
        } finally {
            sessions.logout(phone);
            sessions.logout(tablet);
            sessions.logout(other);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void fileReferenceRaceSerializesWithRestriction(boolean restrictFirst) throws Exception {
        db.execute("""
            INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
                SELECT 'source',company_id,opening_id,assignment_id,created_by,'fixture.pdf',decode('0102','hex'),'fixture'
                FROM t_application;
            UPDATE t_resume SET asset_id='source'
            """);
        var edit=next(approve(assign(success(call(HR,"/privacy/register",registration("CORRECT"))))));
        edit.put("name","Corrected owner");
        var limit=next(approve(assign(success(call(HR,"/privacy/register",registration("RESTRICT"))))));
        var manager=bean(DataSourceTransactionManager.class);
        var jdbc=new JdbcTemplate(Objects.requireNonNull(manager.getDataSource()));
        var worker=Executors.newSingleThreadExecutor();
        var transaction=manager.getTransaction(new DefaultTransactionDefinition());
        try {
            int holder=jdbc.queryForObject("SELECT pg_backend_pid()",Integer.class);
            success(call(BACKUP,"/privacy/execute",restrictFirst ? limit : edit));
            var waiting=worker.submit(() -> call(BACKUP,"/privacy/execute",restrictFirst ? edit : limit));
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
            boolean blocked=false;
            while (!waiting.isDone() && System.nanoTime()<until) {
                blocked=jdbc.queryForObject("SELECT EXISTS(SELECT FROM pg_locks WHERE NOT granted AND ?=ANY(pg_blocking_pids(pid)))",
                        Boolean.class,holder);
                if (blocked) break;
                Thread.sleep(10);
            }
            assertTrue(blocked,"Second command never reached the shared lock");
            assertFalse(waiting.isDone());
            manager.commit(transaction);
            var reply=waiting.get(30,TimeUnit.SECONDS);
            if (restrictFirst) assertNotEquals(0,reply.required("code").asInt());
            else success(reply);
        } finally {
            if (!transaction.isCompleted()) manager.rollback(transaction);
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(15,TimeUnit.SECONDS));
        }
        int versions=restrictFirst ? 1 : 2;
        assertEquals(versions,count("SELECT count(*) FROM t_resume WHERE privacy_state='RESTRICTED'"));
        assertEquals(versions,count("SELECT count(*) FROM t_resume_asset WHERE pdf=decode('0102','hex')"));
        assertEquals(versions-1,count("SELECT count(*) FROM t_application_supplement"));
        assertEquals(versions,count("SELECT count(*) FROM t_privacy_event WHERE operation='EXECUTE'"));
        assertEquals(0,count("SELECT count(*) FROM t_resume WHERE privacy_state='ACTIVE'"));
        denied(perform(HR,org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/application/detail/"+application)));
    }

    @Test
    void contactReview() throws Exception {
        var service=bean(org.openats.modules.application.service.ContactReviewService.class);
        var sender=bean(org.springframework.mail.javamail.JavaMailSender.class);
        var start=Map.of("applicationId",application,"email","changed@example.invalid","basis","IN_PERSON");
        success(call(HR,"/application/portal/"+application,Map.of()));
        denied(call(HR,"/application/contact/start",start));
        var proofs=new java.util.ArrayList<String>();
        try {
            org.springframework.test.util.ReflectionTestUtils.setField(service,"enabled",true);
            org.mockito.Mockito.doAnswer(invocation -> {
                org.springframework.mail.SimpleMailMessage mail=invocation.getArgument(0);
                proofs.add(mail.getText().lines().skip(1).findFirst().orElseThrow());
                return null;
            }).when(sender).send(org.mockito.Mockito.any(org.springframework.mail.SimpleMailMessage.class));
            denied(call(OTHER,"/application/contact/start",start));
            String ticket=success(call(HR,"/application/contact/start",start)).asText();
            var list=success(call(BACKUP,"/privacy/contact/queue",Map.of("companyId",company)));
            assertEquals(1,list.size());
            assertFalse(list.toString().contains("@"));
            var approve=Map.of("applicationId",application,"companyId",company,"version",1,"approve",true);
            denied(call(HR,"/privacy/contact/decide",approve));
            denied(call(BACKUP,"/privacy/contact/decide",Map.of("applicationId",application,
                    "companyId",company,"version",2,"approve",true)));
            assertNotEquals(0,call(HR,"/portal/recover",Map.of("ticket",ticket)).path("code").asInt());
            success(call(BACKUP,"/privacy/contact/decide",approve));
            denied(call(BACKUP,"/privacy/contact/decide",approve));
            success(call(HR,"/portal/recover",Map.of("ticket",ticket)));
            assertEquals(1,proofs.size());
            assertNotEquals(0,call(HR,"/portal/recover",Map.of("ticket",ticket,"proof","bad")).path("code").asInt());
            var claim=Map.of("ticket",ticket,"proof",proofs.get(0));
            assertFalse(success(call(HR,"/portal/recover",claim)).asText().isBlank());
            assertNotEquals(0,call(HR,"/portal/recover",claim).path("code").asInt());
            assertEquals(1,count("SELECT count(*) FROM t_portal_access WHERE email='changed@example.invalid' AND review_state='COMPLETED' AND review_email IS NULL AND review_ticket_hash IS NULL AND account_id IS NULL"));
            var second=Map.of("applicationId",application,"email","alternate@example.invalid","basis","KNOWN_CHANNEL");
            String other=success(call(HR,"/application/contact/start",second)).asText();
            success(call(BACKUP,"/privacy/contact/decide",Map.of("applicationId",application,
                    "companyId",company,"version",3,"approve",false)));
            assertNotEquals(0,call(HR,"/portal/recover",Map.of("ticket",other)).path("code").asInt());
            success(call(HR,"/application/contact/start",second));
            db.update("UPDATE t_portal_access SET review_until=now()-interval '1 second' WHERE application_id=?",application);
            assertEquals(0,success(call(BACKUP,"/privacy/contact/queue",Map.of("companyId",company))).size());
            assertEquals(1,count("SELECT count(*) FROM t_portal_access WHERE review_state='INVALID' AND review_email IS NULL"));
        } finally {
            org.mockito.Mockito.reset(sender);
            org.springframework.test.util.ReflectionTestUtils.setField(service,"enabled",false);
        }
    }
}
