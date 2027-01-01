package org.openats.infrastructure.security;

import java.io.PrintWriter;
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

class TeamPanelIT extends RecruitingPostgresFixture {
    @Test @Timeout(180)
    void mobileCommentUsesRealOwnerAndStoredThread() throws Exception {
        var actions=List.of("OPENING_READ","OPENING_CREATE","TEAM_COLLABORATE");
        bean(RecruitingApprovalProperties.class).getApprovals().get(1).setActions(actions);
        long company=initialize().required("companyId").asLong();
        assertEquals(1L,company);
        var grant=grant(company,"owner");
        grant.put("actions",actions);
        success(send(MANAGER,"grant",grant));
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES(43001,41003)");
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43001,321),(43001,322),(43001,341)");
        var job=Map.of("companyId",company,"departmentId",WEST,"title","Engineer","location","West",
                "ownerEmployeeId",HR,"seatCount",1,"requestId","fixture");
        success(perform(HR,post("/opening/create").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(job))));
        var script=Path.of("../web/tests/browser-v07-team.py").toAbsolutePath();
        var child=new ProcessBuilder("python","-I","-B","-X","utf8",script.toString(),
                System.getProperty("openats.web","../web/dist"),"--mvc").redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try (var writer=new PrintWriter(child.getOutputStream(),true,StandardCharsets.UTF_8);
             var reader=child.inputReader(StandardCharsets.UTF_8)) {
            for (String line; (line=reader.readLine())!=null;) {
                var input=json.readTree(line);
                String path=input.required("path").asText();
                assertTrue(Set.of("/opening/team/overview","/opening/team/thread","/opening/team/write").contains(path));
                var answer=perform(HR,post(path).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(input.required("body"))));
                success(answer);
                writer.println(json.writeValueAsString(answer));
            }
            assertTrue(child.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,child.exitValue());
            assertEquals(1,count("SELECT count(*) FROM t_team_item WHERE actor_id=41003 AND kind='COMMENT' AND body='team-fixture'"));
        } finally {
            if (child.isAlive()) child.destroyForcibly();
            db.batchUpdate("DELETE FROM t_opening_receipt","UPDATE t_opening SET jd_revision_no=NULL",
                    "DELETE FROM t_opening_jd_revision","DELETE FROM t_opening_seat","DELETE FROM t_opening_period","DELETE FROM t_opening");
        }
    }
}
