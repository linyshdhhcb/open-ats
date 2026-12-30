package org.openats.infrastructure.security;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Real editor in two tabs. No login material is visible outside the disposable harness. */
class BrandPanelIT extends RecruitingPostgresFixture {
    @Test @Timeout(180)
    void twoTabsAndRevocation() throws Exception {
        long company=initialize().required("companyId").asLong();
        assertEquals(1,company);
        db.update("insert into t_role_menu(role_id,menu_id) values(43001,400)");
        var approvals=bean(RecruitingApprovalProperties.class).getApprovals().get(1);
        approvals.setConfigActions(List.of("BRAND_CONFIG"));
        Path script=Path.of("..","web","tests","browser-v06-brand.py").toAbsolutePath();
        var child=new ProcessBuilder("python","-I","-B","-X","utf8",script.toString())
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try (var out=new PrintWriter(child.getOutputStream(),true,StandardCharsets.UTF_8);
             var in=child.inputReader(StandardCharsets.UTF_8)) {
            String text;
            int writes=0;
            while ((text=in.readLine())!=null) {
                var command=json.readTree(text);
                String path=command.required("path").asText();
                assertTrue(Set.of("/application/brand/read","/application/brand/publish").contains(path));
                boolean update=path.endsWith("/publish");
                if (update && ++writes==3) approvals.setConfigActions(List.of());
                var result=perform(MANAGER,post(path).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(command.required("body"))));
                if (!update || writes==1) success(result);
                else if (writes==2) assertNotEquals(0,result.required("code").asInt());
                else denied(result);
                out.println(json.writeValueAsString(result));
            }
            assertTrue(child.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,child.exitValue());
            assertEquals(3,writes);
            assertEquals(1,db.queryForObject("select count(*) from t_recruiting_receipt where command='BRAND_CONFIG'",Integer.class));
            assertEquals("First",db.queryForObject(
                    "select config_value::jsonb->>'name' from t_config where config_key='careers_site'",String.class));
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
    }
}
