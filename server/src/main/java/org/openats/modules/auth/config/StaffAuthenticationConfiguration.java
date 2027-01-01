package org.openats.modules.auth.config;

import java.time.Duration;
import org.openats.common.model.SystemEnvironment;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.config.StaffSecurityConfiguration;
import org.openats.infrastructure.security.session.RedisStaffSessions;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.login.service.StaffIdentityService;
import org.openats.modules.auth.login.service.StaffSessionRevocation;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** 员工认证唯一装配入口。 */
@Configuration(proxyBeanMethods = false)
@Import(StaffSecurityConfiguration.class)
public class StaffAuthenticationConfiguration {
    @Bean
    RequestMatcher staffPublicRequests(@Qualifier("documentationRequests") ObjectProvider<RequestMatcher> docs) {
        var path = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                path.matcher(HttpMethod.GET, "/careers/jobs"),
                path.matcher(HttpMethod.GET, "/careers/embed"),
                path.matcher(HttpMethod.POST, "/portal/account/site"),
                path.matcher(HttpMethod.POST, "/portal/account/send"),
                path.matcher(HttpMethod.POST, "/portal/account/login"),
                path.matcher(HttpMethod.POST, "/portal/account/mine"),
                path.matcher(HttpMethod.POST, "/portal/account/draft"),
                path.matcher(HttpMethod.POST, "/portal/account/open"),
                path.matcher(HttpMethod.POST, "/portal/account/bind"),
                path.matcher(HttpMethod.POST, "/portal/account/logout"),
                path.matcher(HttpMethod.POST, "/portal/guest/start"),
                path.matcher(HttpMethod.POST, "/portal/guest/resume"),
                path.matcher(HttpMethod.POST, "/portal/guest/receipt"),
                path.matcher(HttpMethod.POST, "/portal/guest/exit"),
                path.matcher(HttpMethod.POST, "/portal/guest/discard"),
                path.matcher(HttpMethod.POST, "/portal/draft"),
                path.matcher(HttpMethod.POST, "/portal/request"),
                path.matcher(HttpMethod.POST, "/portal/review"),
                path.matcher(HttpMethod.POST, "/portal/verify"),
                path.matcher(HttpMethod.POST, "/portal/intake"),
                path.matcher(HttpMethod.POST, "/portal/save"),
                path.matcher(HttpMethod.POST, "/portal/submit"),
                path.matcher(HttpMethod.POST, "/portal/supplement"),
                path.matcher(HttpMethod.POST, "/portal/withdraw/{version}"),
                path.matcher(HttpMethod.POST, "/portal/respond"),
                path.matcher(HttpMethod.POST, "/portal/joining"),
                path.matcher(HttpMethod.POST, "/portal/book"),
                path.matcher(HttpMethod.POST, "/portal/upload"),
                path.matcher(HttpMethod.POST, "/portal/profile"),
                path.matcher(HttpMethod.POST, "/portal/change"),
                path.matcher(HttpMethod.POST, "/portal/recover"),
                path.matcher(HttpMethod.POST, "/portal/confirm"),
                path.matcher(HttpMethod.POST, "/portal/consent"),
                path.matcher(HttpMethod.POST, "/portal/logout"),
                path.matcher(HttpMethod.POST, "/login"),
                path.matcher(HttpMethod.GET, "/login/getCaptcha"),
                path.matcher(HttpMethod.GET, "/login/getTwoFactorLoginFlag"),
                path.matcher(HttpMethod.GET, "/login/sendEmailCode/{loginName}"),
                docs.getIfAvailable(() -> request -> false));
    }

    @Bean
    StaffIdentityLoader staffIdentityLoader(EmployeeDirectory directory, EmployeeAccess access) {
        return new StaffIdentityService(directory, access);
    }

    @Bean
    StaffSessions staffSessions(StringRedisTemplate redis, SystemEnvironment environment, SecurityPolicy policy,
            @Value("${openats.security.session-lifetime-seconds:2592000}") long lifetime) {
        String namespace = environment.getProjectName() + ":" + environment.getCurrentEnvironment().getValue();
        return new RedisStaffSessions(redis, namespace, Duration.ofSeconds(lifetime), policy::getLoginActiveTimeoutSeconds);
    }

    @Bean
    StaffSessionRevocation staffSessionRevocation(StaffSessions sessions) {
        return new StaffSessionRevocation(sessions);
    }
}
