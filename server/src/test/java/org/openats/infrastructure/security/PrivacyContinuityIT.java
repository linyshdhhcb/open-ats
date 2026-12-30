package org.openats.infrastructure.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** V32/V42. Opt in after building the Vue fixture with --talent. Only isolated local stores and synthetic files. */
class PrivacyContinuityIT extends PrivacyPostgresFixture {
    private static final String TALENT="/application/talent/";

    private JsonNode consent(String purpose,String notice,boolean allow,long previous) throws Exception {
        var body=Map.of("purpose",purpose,"noticeVersion",notice,"granted",allow,"expectedEvent",previous);
        var request=post("/portal/consent").header("X-Portal-Session","local-owner")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    @Test @Timeout(120)
    void talentBeforeAndAfterWithdrawal() throws Exception {
        var rights=new HashSet<>(approved.getActions());
        rights.add("RESUME_REUSE");
        approved.setActions(List.copyOf(rights));
        db.update("UPDATE t_recruiting_assignment SET actions=actions||',RESUME_REUSE' WHERE employee_id=?",HR);
        var reader=grant(company,"reader");
        reader.put("employeeId",OTHER);
        reader.put("actions",List.of("OPENING_READ","APPLICATION_READ","RESUME_READ"));
        success(send(MANAGER,"grant",reader));
        db.update("""
            INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,session_hash,verified_at,session_until)
            VALUES (?,?,'person@example.invalid',repeat('b',64),encode(sha256(convert_to('local-owner','UTF8')),'hex'),
                   now(),now()+interval '1 hour')
            """,company,application);
        long grant=success(consent("TALENT","TALENT-1",true,0)).required("history").required(0).required("eventId").asLong();
        success(consent("INTERVIEW_CONTACT","INTERVIEW-1",true,0));
        long job=success(call(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,"title","Transfer",
                "location","West","ownerEmployeeId",HR,"seatCount",1,"requestId","next-opening"))).required("openingId").asLong();
        success(call(HR,TALENT+"add",Map.of("id",application,"category","SYNTHETIC","tags",List.of("sample"))));
        long member=success(call(HR,TALENT+"list",Map.of("company",company))).required(0).required("id").asLong();
        String expiry=Instant.now().plusSeconds(7200).toString();
        var plan=Map.of("id",member,"opening",job,"until",expiry);
        success(call(HR,TALENT+"share",Map.of("id",member,"employee",OTHER,"until",expiry,"download",false)));
        assertEquals("Synthetic original",success(call(OTHER,TALENT+"detail",Map.of("id",member))).required("text").asText());
        success(call(HR,TALENT+"invite",plan));

        var sample=Map.of("actor",HR,"company",context(HR).required(0),"target",Map.of("title","Transfer","openingId",job));
        var script=Path.of("..","web","tests","browser-v06-talent.py").toAbsolutePath();
        var child=new ProcessBuilder("python","-I","-B","-X","utf8",script.toString())
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        long converted=0;
        boolean withdrawn=false,hidden=false;
        try (var out=new PrintWriter(child.getOutputStream(),true,StandardCharsets.UTF_8);
             var in=child.inputReader(StandardCharsets.UTF_8)) {
            out.println(json.writeValueAsString(sample));
            String line;
            while ((line=in.readLine())!=null) {
                var request=json.readTree(line);
                String path=request.required("path").asText();
                JsonNode result;
                if ("fixture/queue".equals(path)) {
                    assertTrue(converted>0);
                    result=call(HR,TALENT+"invite",plan);
                    success(result);
                } else if ("fixture/revoke".equals(path)) {
                    assertEquals(1,count("SELECT count(*) FROM t_talent_invite WHERE status='PENDING'"));
                    result=consent("TALENT","TALENT-1",false,grant);
                    success(result);
                    withdrawn=true;
                } else {
                    assertTrue(Set.of(TALENT+"list",TALENT+"detail",TALENT+"verify",TALENT+"convert").contains(path));
                    Map<String,Object> body=json.convertValue(request.required("input"),new TypeReference<>(){});
                    result=call(HR,path,body);
                    if (withdrawn && path.endsWith("/detail")) {
                        denied(result);
                        hidden=true;
                    } else {
                        var reply=success(result);
                        if (path.endsWith("/convert")) converted=reply.asLong();
                        if (withdrawn) assertEquals(0,reply.size());
                    }
                }
                out.println(json.writeValueAsString(result));
            }
            assertTrue(child.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,child.exitValue());
            assertTrue(withdrawn && hidden);
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
        denied(call(OTHER,TALENT+"detail",Map.of("id",member)));
        assertEquals(0,count("SELECT count(*) FROM t_talent_access"));
        assertEquals(1,count("SELECT count(*) FROM t_talent_member WHERE revoked_at IS NOT NULL"));
        assertEquals(1,count("SELECT count(*) FROM t_talent_invite WHERE status='CANCELLED'"));
        assertEquals(converted,db.queryForObject("SELECT result_id FROM t_talent_invite WHERE status='CONVERTED'",Long.class));
        assertNotEquals(application,converted);
        assertEquals(2,count("SELECT count(*) FROM t_application WHERE terminal_at IS NULL AND privacy_state='ACTIVE'"));
        assertEquals("GRANT",db.queryForObject("SELECT action FROM t_portal_event WHERE purpose='INTERVIEW_CONTACT'",String.class));
    }

    @Test @Timeout(120)
    void externalReceiptAfterDatabaseRestart(@TempDir Path isolatedHolder) throws Exception {
        var copy=assign(success(call(HR,"/privacy/register",registration("COPY"))));
        var decision=next(copy);
        decision.putAll(Map.of("decision","APPROVE","recipient","LOCAL-HOLDER","availableUntil",Instant.now().plusSeconds(900).toString()));
        var approvedCopy=success(call(BACKUP,"/privacy/review",decision));
        var ready=success(call(BACKUP,"/privacy/execute",next(approvedCopy)));
        var delivery=next(ready);
        delivery.put("recipient","LOCAL-HOLDER");
        Path held=isolatedHolder.resolve("synthetic-personal-copy.json");
        String content=success(call(BACKUP,"/privacy/download",delivery)).asText();
        Files.writeString(held,content);
        assertTrue(Files.readString(held).contains("Synthetic original"));

        db.execute("""
            BEGIN;
            UPDATE t_stage_visit SET exited_at=now() WHERE exited_at IS NULL;
            UPDATE t_application SET terminal_at=now(),terminal_recorded_at=now(),stage='WITHDRAWN';
            COMMIT;
            """);
        var approval=grant(company,"retain-policy");
        approval.remove("departmentId");
        approval.put("roleCode","R03");
        approval.put("employeeId",BACKUP);
        approval.put("actions",List.of("PRIVACY_POLICY"));
        success(send(MANAGER,"grant",approval));
        var policy=body();
        policy.putAll(Map.of("purpose","APPLICATION","outcome","ENDED","anchor","TERMINAL",
                "days",0,"recoveryDays",0,"version",0,"enabled",true));
        success(call(BACKUP,"/privacy/policy",policy));
        var row=approve(assign(success(call(HR,"/privacy/register",registration("ERASE")))));
        var limited=success(call(BACKUP,"/privacy/execute",next(row)));
        var uncertain=next(approve(limited));
        uncertain.put("permanent",true);
        var waiting=success(call(BACKUP,"/privacy/execute",uncertain));
        assertEquals("RECHECK",waiting.required("status").asText());
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='PERMANENT'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE privacy_state='RESTRICTED'"));
        // Only the disposable cluster is restarted. The recipient's copy is separate from the database.
        var pool=(com.alibaba.druid.pool.DruidDataSource)bean(javax.sql.DataSource.class);
        pool.close();
        restartFixtureDatabase();
        pool.restart();
        pool.init();
        assertEquals(content,Files.readString(held));
        assertEquals(waiting,success(call(BACKUP,"/privacy/execute",uncertain)));
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event WHERE operation='CLEAN'"));
        Files.delete(held);
        assertFalse(Files.exists(held));
        var resume=next(approve(waiting));
        resume.put("permanent",true);
        resume.put("externalReceipt","LOCAL-HOLDER-REMOVED");
        var result=success(call(BACKUP,"/privacy/execute",resume));
        assertEquals("DONE",result.required("status").asText());
        assertEquals(result,success(call(BACKUP,"/privacy/execute",resume)));
        assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='PERMANENT' AND basis_ref='LOCAL-HOLDER-REMOVED'"));
        assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='CLEAN' AND result='ERASED'"));
        assertEquals(1,count("SELECT count(*) FROM t_resume WHERE privacy_state='ERASED' AND resume_text IS NULL"));
        assertEquals(0,count("SELECT count(*) FROM t_privacy_event e WHERE row_to_json(e)::text LIKE '%Synthetic original%'"));
        assertEquals(1,count("SELECT count(*) FROM t_recovery_change WHERE object_type='t_privacy_event' AND object_key->>'operation'='PERMANENT'"));
    }
}
