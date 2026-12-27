package org.openats.infrastructure.web;

import io.swagger.v3.oas.models.Operation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openats.infrastructure.config.SwaggerConfig;
import org.openats.modules.auth.login.controller.LoginController;
import org.openats.modules.auth.security.controller.SecurityPolicyController;
import org.openats.modules.system.config.controller.ConfigController;
import org.springframework.boot.LazyInitializationBeanFactoryPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;

class ApiOperationCustomizerTest {
    private final ApiOperationCustomizer metadata = new ApiOperationCustomizer();

    @ParameterizedTest
    @CsvSource({"dev,true,true", "test,true,true", "dev,false,false", "test,,false",
            "pre,true,false", "prod,true,false", "prod,false,false", "unknown,true,false"})
    void documentationPublicPathsRequireOptInAndNonProductionProfile(String profile, String enabled, boolean allowed) {
        var env = new MockEnvironment().withProperty("spring.profiles.active", profile)
                .withProperty("springdoc.swagger-ui.server-base-url", "http://localhost");
        if (enabled != null) env.setProperty("springdoc.api-docs.enabled", enabled);
        try (var context = new AnnotationConfigApplicationContext()) {
            context.setEnvironment(env);
            context.addBeanFactoryPostProcessor(new LazyInitializationBeanFactoryPostProcessor());
            context.register(SwaggerConfig.class);
            context.refresh();
            assertThat(context.containsBean("documentationRequests")).isEqualTo(allowed);
            if (!allowed) return;
            var docs = context.getBean("documentationRequests", RequestMatcher.class);
            for (String path : new String[]{"/v3/api-docs", "/v3/api-docs/group", "/swagger-ui/index.html",
                    "/swagger-ui.html", "/doc.html"}) {
                assertThat(docs.matches(new MockHttpServletRequest("GET", path))).as(path).isTrue();
                assertThat(docs.matches(new MockHttpServletRequest("POST", path))).as(path).isFalse();
            }
            assertThat(docs.matches(new MockHttpServletRequest("GET", "/login/getLoginInfo"))).isFalse();
        }
    }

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
