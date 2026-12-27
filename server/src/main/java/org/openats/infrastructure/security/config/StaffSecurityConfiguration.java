package org.openats.infrastructure.security.config;

import org.openats.common.annotation.AdministratorOnly;
import org.openats.infrastructure.security.authentication.StaffBearerFilter;
import org.openats.infrastructure.security.authentication.StaffTokenAuthenticationProvider;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.handler.StaffSecurityErrors;
import org.openats.infrastructure.security.session.StaffSessions;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.Pointcuts;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Role;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** 由员工认证配置显式导入，统一注册请求认证和方法授权。 */
@EnableWebSecurity
@EnableMethodSecurity
public class StaffSecurityConfiguration {
    @Bean
    static PermissionChecker permission() {
        return new PermissionChecker();
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor administratorOnly(PermissionChecker permission) {
        var classes = AnnotationMatchingPointcut.forClassAnnotation(AdministratorOnly.class);
        var methods = AnnotationMatchingPointcut.forMethodAnnotation(AdministratorOnly.class);
        return new AuthorizationManagerBeforeMethodInterceptor(Pointcuts.union(classes, methods),
                (authentication, invocation) -> new AuthorizationDecision(permission.isAdministrator()));
    }

    @Bean
    StaffSecurityErrors staffSecurityErrors() {
        return new StaffSecurityErrors();
    }

    @Bean
    SecurityFilterChain staffSecurityFilterChain(HttpSecurity http, StaffSessions sessions, StaffIdentityLoader identities,
            @Qualifier("staffPublicRequests") RequestMatcher publicRequests, StaffSecurityErrors errors) throws Exception {
        var manager = new ProviderManager(new StaffTokenAuthenticationProvider(sessions, identities));
        var bearer = new StaffBearerFilter(publicRequests, manager, errors);
        return http
                .cors(Customizer.withDefaults())
                // 仅认证主动携带的 Authorization 头，不接收 Cookie 或容器会话。
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(m -> m.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(h -> h.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .authorizeHttpRequests(r -> r.requestMatchers(publicRequests).permitAll().anyRequest().authenticated())
                .addFilterBefore(bearer, AnonymousAuthenticationFilter.class)
                .build();
    }
}
