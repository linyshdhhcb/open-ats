package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.constant.RedisKeyConstants;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.system.api.SecurityPolicy;
import org.openats.modules.system.api.SecurityPolicyDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Anonymous login metadata, administrator-only policy and separate audit actions. */
class AuthenticationAccessPostgresTest extends ManagementPostgresFixture {
    private static final String LOGIN = "/support/loginLog/page/query";
    private static final String OPERATIONS = "/support/operateLog/page/query";
    private static final String DETAIL = "/support/operateLog/detail/";
    private static final String POLICY = "/support/protect/level3protect/getConfig";
    private final ObjectMapper json = new ObjectMapper();
    private String viewer, admin;

    @BeforeAll
    void seed() {
        db.batchUpdate("""
                INSERT INTO t_employee(employee_id,login_name,login_pwd,actual_name,department_id,
                                       disabled_flag,deleted_flag,administrator_flag) VALUES
                    (10001,'viewer','','Viewer',1,false,false,false), (10002,'manager','','Manager',1,false,false,true)
                """, "INSERT INTO t_role(role_id,role_name,role_code) VALUES (10010,'Audit','audit')",
                "INSERT INTO t_role_employee(role_id,employee_id) VALUES (10010,10001)", """
                INSERT INTO t_login_fail(login_fail_id,user_id,user_type,login_name,login_fail_count,lock_flag,login_lock_begin_time)
                VALUES (10101,10001,1,'Viewer',3,true,'2025-02-01 23:59:59'),
                       (10102,10002,1,'Viewer2',1,false,'2025-02-01 10:00'),
                       (10103,10003,1,'Viewer3',3,true,'2025-02-02'),
                       (10104,10004,1,'Other',3,true,'2025-02-01')
                """, """
                INSERT INTO t_login_log(login_log_id,user_id,user_type,user_name,login_ip,login_result,create_time)
                VALUES (10201,10001,1,'Viewer','192.0.2.1',1,'2025-02-01'),
                       (10202,10002,1,'Manager','192.0.2.2',1,'2025-02-01 23:59:59'),
                       (10203,10002,2,'Manager','192.0.2.2',1,'2025-02-01'),
                       (10204,10002,1,'Manager','192.0.2.2',1,'2025-02-02'),
                       (10205,10001,2,'Viewer','192.0.2.1',1,'2025-02-01')
                """, """
                INSERT INTO t_operate_log(operate_log_id,operate_user_id,operate_user_type,operate_user_name,
                                          module,url,success_flag,create_time)
                VALUES (10301,10001,1,'Viewer','Files','/list',true,'2025-02-01'),
                       (10302,10002,1,'Manager','Files','/list',true,'2025-02-01 23:59:59'),
                       (10303,10002,2,'Manager','Files','/list',true,'2025-02-01'),
                       (10304,10002,1,'Manager','Files','/list',false,'2025-02-01'),
                       (10305,10002,1,'Manager','Files','/info',true,'2025-02-01'),
                       (10306,10001,2,'Viewer','Files','/list',true,'2025-02-01')
                """);
        var sessions = bean(StaffSessions.class);
        viewer = sessions.issue(10001, LoginDeviceEnum.PC);
        admin = sessions.issue(10002, LoginDeviceEnum.PC);
    }

    @BeforeEach
    void clearGrants() {
        db.update("DELETE FROM t_role_menu WHERE role_id=10010");
    }

    private void grant(int button) {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (10010,?)", button);
    }

    private JsonNode request(MockHttpServletRequestBuilder builder, String token, int expected) throws Exception {
        if (token != null) builder.header("Authorization", "Bearer " + token);
        var result = mvc.perform(builder).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(expected));
        if (expected != 0) result.andExpect(jsonPath("$.data").doesNotExist());
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).path("data");
    }

    private String verifyCaptcha(JsonNode data) {
        assertEquals(3, data.size());
        assertThat(data.required("captchaBase64Image").asText()).startsWith("data:image/jpeg;base64,");
        assertEquals(65, data.required("expireSeconds").asInt());
        String uuid = data.required("captchaUuid").textValue();
        assertThat(uuid).isNotBlank();
        String key = bean(RedisService.class).generateRedisKey(RedisKeyConstants.Support.CAPTCHA, uuid);
        assertThat(bean(StringRedisTemplate.class).getExpire(key)).isBetween(1L, 65L);
        return key;
    }

    @Test
    void publicAndStaffCaptchasHaveSeparateExpiringKeys() throws Exception {
        String pattern = bean(RedisService.class).generateRedisKey(RedisKeyConstants.Support.CAPTCHA, "*");
        var cache = bean(StringRedisTemplate.class);
        String first = verifyCaptcha(request(get("/login/getCaptcha"), null, 0));
        request(get("/support/captcha"), null, 30007);
        assertThat(cache.keys(pattern)).containsExactly(first);
        String second = verifyCaptcha(request(get("/support/captcha"), viewer, 0));
        assertNotEquals(first, second);
        assertThat(cache.keys(pattern)).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void policyFlagsUseIndependentSettings() throws Exception {
        var service = bean(SecurityPolicy.class);
        var original = service.currentConfiguration();
        var config = json.readValue(original, SecurityPolicyDTO.class);
        try {
            for (boolean twoFactor : List.of(true, false)) {
                for (boolean complexity : List.of(true, false)) {
                    config.setTwoFactorLoginEnabled(twoFactor);
                    config.setPasswordComplexityEnabled(complexity);
                    assertTrue(service.updateSecurityPolicy(config).getOk());
                    var publicFlag = request(get("/login/getTwoFactorLoginFlag"), null, 0);
                    var staffFlag = request(get("/employee/getPasswordComplexityEnabled"), viewer, 0);
                    assertTrue(publicFlag.isBoolean() && staffFlag.isBoolean());
                    assertEquals(twoFactor, publicFlag.booleanValue());
                    assertEquals(complexity, staffFlag.booleanValue());
                }
            }
        } finally {
            assertTrue(service.updateSecurityPolicy(json.readValue(original, SecurityPolicyDTO.class)).getOk());
        }
    }

    @Test
    void onlyAdministratorReadsFullPolicy() throws Exception {
        String sql = "SELECT config_value FROM t_config WHERE config_key='level3_protect_config'";
        String versionSql = "SELECT xmin::text FROM t_config WHERE config_key='level3_protect_config'";
        String stored = db.queryForObject(sql, String.class);
        String version = db.queryForObject(versionSql, String.class);
        request(get(POLICY), null, 30007);
        request(get(POLICY), viewer, 30005);
        assertTrue(stored.equals(request(get(POLICY), admin, 0).textValue()));
        assertEquals(version, db.queryForObject(versionSql, String.class));
    }

    private JsonNode page(String path, String filter, String token, int code) throws Exception {
        String body = "{\"pageNum\":1,\"pageSize\":10,\"searchCount\":true," + filter + "}";
        return request(post(path).contentType(MediaType.APPLICATION_JSON).content(body), token, code);
    }

    private JsonNode onlyRow(JsonNode page, String id, long expected) {
        assertEquals(1, page.required("total").asLong());
        assertEquals(1, page.required("list").size());
        JsonNode row = page.required("list").get(0);
        assertEquals(expected, row.required(id).asLong());
        return row;
    }

    private List<String> auditRows() {
        return db.queryForList("""
                SELECT 'f' || login_fail_id || '/' || xmin::text AS version FROM t_login_fail
                UNION ALL SELECT 'l' || login_log_id || '/' || xmin::text FROM t_login_log
                UNION ALL SELECT 'o' || operate_log_id || '/' || xmin::text FROM t_operate_log
                ORDER BY version
                """, String.class);
    }

    @Test
    void administratorFiltersLoginFailures() throws Exception {
        var before = auditRows();
        String path = "/support/protect/loginFail/queryPage";
        String criteria = """
                "loginName":"VIEW","lockFlag":true,
                "loginLockBeginTimeBegin":"2025-02-01","loginLockBeginTimeEnd":"2025-02-01"
                """;
        page(path, criteria, null, 30007);
        page(path, criteria, viewer, 30005);
        var row = onlyRow(page(path, criteria, admin, 0), "loginFailId", 10101);
        assertEquals(1, row.required("lockFlag").intValue());
        assertEquals(3, row.required("loginFailCount").intValue());
        assertEquals(before, auditRows());
    }

    @Test
    void loginQueryUsesActionAndKeepsPersonalScopeSeparate() throws Exception {
        var before = auditRows();
        String actor = "\"userId\":10002,\"userType\":1";
        String criteria = actor + """
                ,"userName":"MAN","ip":"192.0.2.2","startDate":"2025-02-01","endDate":"2025-02-01"
                """;
        page(LOGIN, criteria, viewer, 30005);
        grant(203);
        onlyRow(page(LOGIN, criteria, viewer, 0), "loginLogId", 10202);
        onlyRow(page(LOGIN + "/login", "\"userId\":10002,\"userType\":2", viewer, 0), "loginLogId", 10201);
        assertEquals(before, auditRows());
    }

    @Test
    void operationQueryDoesNotGrantDetailOrChangePersonalScope() throws Exception {
        var before = auditRows();
        String criteria = """
                "operateUserId":10002,"operateUserType":1,"keywords":"FILE","requestKeywords":"LIST","successFlag":true
                """;
        grant(204);
        onlyRow(page(OPERATIONS, criteria, viewer, 0), "operateLogId", 10302);
        onlyRow(page(OPERATIONS + "/login", "\"operateUserId\":10002,\"operateUserType\":2", viewer, 0),
                "operateLogId", 10301);
        request(get(DETAIL + 10302), viewer, 30005);
        page(LOGIN, "\"userId\":10002", viewer, 30005);
        assertEquals(before, auditRows());
    }

    @Test
    void detailIsIndependentAndUsesRequestedId() throws Exception {
        var before = auditRows();
        grant(205);
        page(OPERATIONS, "\"operateUserId\":10002", viewer, 30005);
        JsonNode row = request(get(DETAIL + 10305), viewer, 0);
        assertEquals(10305, row.required("operateLogId").asLong());
        assertEquals(10002, row.required("operateUserId").asLong());
        assertEquals("/info", row.required("url").textValue());
        request(get(DETAIL + 99999), viewer, 30002);
        assertEquals(before, auditRows());
    }
}
