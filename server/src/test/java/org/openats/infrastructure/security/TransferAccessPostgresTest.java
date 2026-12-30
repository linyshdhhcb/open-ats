package org.openats.infrastructure.security;

import java.time.Instant;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class TransferAccessPostgresTest extends RecruitingPostgresFixture {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path privateDir;

    private JsonNode call(long actor, String operation, Object request) throws Exception {
        return perform(actor, post("/recruiting/transfer/"+operation).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(request)));
    }

    @Test void limitedTransfer() throws Exception {
        long company = initialize().required("companyId").asLong();
        var approved=bean(RecruitingApprovalProperties.class).getApprovals().get(1);
        approved.setActions(List.of("TRANSFER_EXPORT"));
        approved.setTransferRecipient("custodian-A");
        approved.setTransferEmployeeIds(List.of(HR));
        var grant = grant(company,"transfer1");
        grant.put("actions",List.of("TRANSFER_EXPORT"));
        grant.put("validUntil",Instant.now().plusSeconds(3600).toString());
        grant.put("fields",List.of());
        var limited=success(send(MANAGER,"grant",grant)).required("assignmentId").asLong();
        var input = new HashMap<String,Object>();
        input.put("companyId",company);
        input.put("assignmentId",limited);
        input.put("recipient","custodian-A");
        input.put("requestId","portable1");
        input.put("scope","COMPANY_WITH_ORIGINALS");
        denied(call(ADMIN,"request",input));
        denied(call(HR,"request",input));
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (43001,41003)");
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,430)");
        denied(call(HR,"request",input));
        grant.remove("departmentId");
        grant.put("requestId","transfer2");
        long full = success(send(MANAGER,"grant",grant)).required("assignmentId").asLong();
        input.put("assignmentId",full);
        input.put("recipient","other");
        denied(call(HR,"request",input));
        input.put("recipient","custodian-A");
        try {
            var requested=success(call(HR,"request",input));
            assertEquals(requested,success(call(HR,"request",input)));
            assertEquals("REQUESTED",requested.required("status").asText());
            assertEquals(1,success(call(HR,"list",Map.of("companyId",company,"assignmentId",full))).size());
            var key = Map.of("companyId",company,"assignmentId",full,
                    "recipient","custodian-A","packageId",requested.required("packageId").asText());
            denied(call(ADMIN,"download",key));
            denied(call(HR,"download",key));
            byte[] sealed = new byte[256];
            new java.security.SecureRandom().nextBytes(sealed);
            String hash=org.apache.commons.codec.digest.DigestUtils.sha256Hex(sealed);
            org.springframework.test.util.ReflectionTestUtils.setField(
                    bean(org.openats.modules.recruiting.service.TransferService.class),"directory",privateDir.toString());
            db.update("UPDATE t_transfer_batch SET status='READY',digest=?",hash);
            var path=privateDir.resolve(requested.required("packageId").asText()+".oats");
            java.nio.file.Files.write(path,new byte[]{1});
            denied(call(HR,"download",key));
            java.nio.file.Files.write(path,sealed);
            var wrong=new HashMap<String,Object>(key);
            wrong.put("recipient","other");
            denied(call(HR,"download",wrong));
            var result=performRaw(HR,post("/recruiting/transfer/download")
                    .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(key)));
            assertEquals("no-store",result.getHeader("Cache-Control"));
            assertArrayEquals(sealed,result.getContentAsByteArray());
            denied(call(HR,"download",key));
            assertEquals(1,db.queryForObject("select count(*) from t_transfer_batch where status='CLAIMED'",Integer.class));
            var ack=new HashMap<String,Object>(key);
            ack.put("digest","0".repeat(64));
            denied(call(HR,"acknowledge",ack));
            ack.put("digest",hash);
            assertTrue(success(call(HR,"acknowledge",ack)).asBoolean());
            var at=db.queryForObject("select delivered_at::text from t_transfer_batch",String.class);
            assertTrue(success(call(HR,"acknowledge",ack)).asBoolean());
            assertEquals(at,db.queryForObject("select delivered_at::text from t_transfer_batch",String.class));
            assertEquals(1,db.queryForObject("select count(*) from t_transfer_batch where status='DELIVERED'",Integer.class));
            input.put("requestId","portable2");
            success(call(HR,"request",input));
            approved.setTransferEmployeeIds(List.of());
            denied(call(HR,"request",input));
            assertEquals(1,db.queryForObject("select count(*) from t_transfer_batch where status='REQUESTED'",Integer.class));
        } finally {
            db.update("DELETE FROM t_transfer_batch");
        }
    }
}
