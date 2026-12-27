package org.openats.infrastructure.security;

import jakarta.servlet.Filter;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.openats.OpenAtsApplication;
import org.openats.common.enums.SystemEnvironmentEnum;
import org.openats.common.model.SystemEnvironment;
import org.openats.infrastructure.security.authentication.StaffBearerFilter;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.openats.modules.auth.login.controller.LoginController;
import org.openats.modules.auth.login.service.LoginService;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.DelegatingFilterProxyRegistrationBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.request.async.WebAsyncManagerIntegrationFilter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StaffSecurityRegistrationTest {

    // Let Boot process the real entry point's exclusions in a servlet slice without data stores.
    @EnableWebMvc
    @ComponentScan(basePackageClasses = StaffAuthenticationConfiguration.class)
    @ImportAutoConfiguration({SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class,
            UserDetailsServiceAutoConfiguration.class})
    static class ServletSlice {}

    @Test
    void defaultMvcRegistersOneChainAndRejectsMalformedCredentials() {
        String exclusions = Arrays.stream(OpenAtsApplication.class.getAnnotation(SpringBootApplication.class).exclude())
                .map(Class::getName).collect(Collectors.joining(","));
        var directory = mock(EmployeeDirectory.class);
        var redis = mock(StringRedisTemplate.class);
        var login = mock(LoginService.class);
        new WebApplicationContextRunner()
                .withPropertyValues("spring.autoconfigure.exclude=" + exclusions)
                .withUserConfiguration(ServletSlice.class, LoginController.class)
                .withInitializer(ctx -> {
                    ctx.getBeanFactory().registerSingleton("loginService", login);
                    ctx.getBeanFactory().registerSingleton("stringRedisTemplate", redis);
                })
                .withBean(SystemEnvironment.class, () -> new SystemEnvironment(false, "openats", SystemEnvironmentEnum.TEST))
                .withBean(SecurityPolicy.class, () -> mock(SecurityPolicy.class))
                .withBean(EmployeeDirectory.class, () -> directory)
                .withBean(EmployeeAccess.class, () -> mock(EmployeeAccess.class))
                .run(context -> {
                    assertThat(context).hasNotFailed()
                            .doesNotHaveBean(UserDetailsService.class)
                            .hasSingleBean(SecurityFilterChain.class)
                            .hasSingleBean(FilterChainProxy.class)
                            .hasSingleBean(DelegatingFilterProxyRegistrationBean.class)
                            .hasSingleBean(StaffSessions.class)
                            .hasBean("preAuthorizeAuthorizationMethodInterceptor");
                    var filters = context.getBean(SecurityFilterChain.class).getFilters();
                    assertThat(filters).extracting(f -> f.getClass().getName()).containsSubsequence(
                            WebAsyncManagerIntegrationFilter.class.getName(),
                            SecurityContextHolderFilter.class.getName(),
                            StaffBearerFilter.class.getName());
                    var mvc = MockMvcBuilders.webAppContextSetup(context.getSourceApplicationContext())
                            .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
                    mvc.perform(get("/login/getTwoFactorLoginFlag"))
                            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
                    mvc.perform(get("/login/getLoginInfo"))
                            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(30007));
                    mvc.perform(get("/login/getLoginInfo").header("Authorization", "Bearer invalid"))
                            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(30007));
                    verifyNoInteractions(login, directory, redis);
                    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
                });
    }
}
