package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class BrandAccessPostgresTest extends RecruitingPostgresFixture {
    private JsonNode call(long actor, String path, Object request) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(request)));
    }

    @Test
    void brandPublication() throws Exception {
        long company = initialize().required("companyId").asLong();
        var approval = bean(RecruitingApprovalProperties.class).getApprovals().get(1);
        var read = Map.of("companyId", company);
        String path = "/application/brand/";
        db.update("insert into t_role_menu(role_id,menu_id) values (43001,400)");
        denied(call(MANAGER, path + "read", read));
        approval.setConfigActions(List.of("BRAND_CONFIG"));
        denied(call(ADMIN, path + "read", read));
        var first = success(call(MANAGER, path + "read", read));
        String digest = first.required("digest").asText();
        assertTrue(first.required("site").has("headlineEn"));
        for (String value : List.of("http://untrusted.invalid/x.png", "//untrusted.invalid/y.png",
                "/api/admin.png", "/brand/../secret.png", "/brand/payload.svg", "/brand/a.png?secret=x")) {
            assertNotEquals(0,call(MANAGER,path + "publish",Map.of("companyId",company,"requestId","bad",
                    "digest",digest,"site",Map.of("logo",value))).required("code").asInt());
        }
        var site = Map.of("name","甲","nameTw","甲繁","nameEn","A","logo","/careers/team.png");
        var edit = Map.of("companyId",company,"requestId","save","digest",digest,"site",site);
        var winner = success(call(MANAGER,path+"publish",edit));
        assertEquals(winner, success(call(MANAGER,path+"publish",edit)));
        for (String id : List.of("save","second")) {
            assertNotEquals(0,call(MANAGER,path+"publish",Map.of("companyId",company,"requestId",id,
                    "digest",digest,"site",Map.of("name","B"))).required("code").asInt());
        }
        assertEquals("甲繁",success(call(HR,"/portal/account/site",Map.of())).required("nameTw").asText());
        var before = db.queryForMap("select * from t_config where config_key='careers_site'");
        denied(call(ADMIN,"/support/config/add",Map.of("configName","site","configKey","CAREERS_SITE","configValue","x")));
        denied(call(ADMIN,"/support/config/update",Map.of("configId",before.get("config_id"),
                "configName","site","configKey","other","configValue","x")));
        approval.setConfigActions(List.of());
        denied(call(MANAGER,path+"publish",edit));
        assertEquals(before, db.queryForMap("select * from t_config where config_key='careers_site'"));
        assertEquals(1, db.queryForObject("select count(*) from t_recruiting_receipt where command='BRAND_CONFIG'",Integer.class));
    }
}
