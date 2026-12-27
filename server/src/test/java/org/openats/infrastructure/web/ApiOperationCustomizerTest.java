package org.openats.infrastructure.web;

import io.swagger.v3.oas.models.Operation;
import org.junit.jupiter.api.Test;
import org.openats.modules.auth.login.controller.LoginController;
import org.openats.modules.auth.security.controller.SecurityPolicyController;
import org.openats.modules.system.config.controller.ConfigController;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;

class ApiOperationCustomizerTest {
    private final ApiOperationCustomizer metadata = new ApiOperationCustomizer();

    @Test
    void reflectsPublicAdminAndPermissionProtectedEndpoints() throws Exception {
        var captcha = metadata.customize(new Operation(), new HandlerMethod(new LoginController(), "getCaptcha"));
        assertThat(captcha.getSecurity()).isEmpty();
        var admin = metadata.customize(new Operation(), new HandlerMethod(new SecurityPolicyController(), "getConfig"));
        assertThat(admin.getDescription()).contains("仅管理员");
        var action = metadata.customize(new Operation().description("保留原说明"),
                new HandlerMethod(new ConfigController(), "queryByKey", String.class));
        assertThat(action.getDescription()).contains("保留原说明", "support:config:query");
        assertThat(action.getSecurity()).isNull();
    }
}
