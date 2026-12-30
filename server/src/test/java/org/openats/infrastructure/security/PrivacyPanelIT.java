package org.openats.infrastructure.security;

import com.fasterxml.jackson.core.type.TypeReference;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

/** Optional real Vue → MockMvc → disposable PostgreSQL journey. Browser never receives a staff session. */
class PrivacyPanelIT extends PrivacyPostgresFixture {
    @Test @Timeout(120)
    void reviewAndRevoke() throws Exception {
        var row = assign(success(call(HR,"/privacy/register",registration("CORRECT"))));
        var sample = Map.of("actor",BACKUP,"company",context(BACKUP).required(0),
                "request",row.required("id").asLong());
        var script = Path.of("..","web","tests","browser-v06-privacy.py").toAbsolutePath();
        var child = new ProcessBuilder("python","-I","-B","-X","utf8",script.toString(),"--mvc")
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try (var out = new PrintWriter(child.getOutputStream(),true,StandardCharsets.UTF_8);
             var in = child.inputReader(StandardCharsets.UTF_8)) {
            out.println(json.writeValueAsString(sample));
            String line;
            boolean reviewed=false, revoked=false, staleDenied=false;
            while ((line=in.readLine())!=null) {
                var request=json.readTree(line);
                var path=request.required("path").asText();
                assertTrue(Set.of("/privacy/query","/privacy/review","/privacy/execute").contains(path));
                if (path.equals("/privacy/execute")) {
                    assertTrue(reviewed);
                    approved.setPrivacyEmployeeIds(List.of());
                    revoked=true;
                }
                Map<String,Object> input=json.convertValue(request.required("input"),new TypeReference<>(){});
                var result=call(BACKUP,path,input);
                if (revoked) {
                    denied(result);
                    if (path.equals("/privacy/execute")) staleDenied=true;
                } else {
                    var reply=success(result);
                    if (path.equals("/privacy/review")) {
                        assertEquals("EXECUTING",reply.required("status").asText());
                        reviewed=true;
                    }
                }
                out.println(json.writeValueAsString(result));
            }
            assertTrue(child.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,child.exitValue());
            assertTrue(staleDenied);
            assertEquals(1,count("SELECT count(*) FROM t_privacy_event WHERE operation='REVIEW'"));
            assertEquals(0,count("SELECT count(*) FROM t_application_supplement"));
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
    }
}
