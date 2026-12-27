package org.openats.infrastructure.security.authentication;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openats.infrastructure.security.handler.StaffSecurityErrors;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** 仅由新 SecurityFilterChain 持有，不能注册成 Servlet 容器的全局 Filter。 */
@Slf4j
@RequiredArgsConstructor
public final class StaffBearerFilter extends OncePerRequestFilter {
    private final RequestMatcher publicRequests;
    private final AuthenticationManager authenticationManager;
    private final StaffSecurityErrors errors;

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        // A resumed dispatch must still validate the session, even after a successful Callable.
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            // 重登、获取验证码时允许浏览器仍携带旧令牌，但不建立身份。
            if (!publicRequests.matches(request)) authenticate(request);
        } catch (AuthenticationException ex) {
            errors.commence(request, response, ex);
            return;
        } catch (RuntimeException ex) {
            log.error("员工认证服务不可用，异常类型 {}", ex.getClass().getSimpleName());
            errors.commence(request, response, new AuthenticationServiceException("员工认证服务不可用"));
            return;
        }
        // SecurityContextHolderFilter owns dispatch cleanup. Spring MVC integrates Callable workers separately.
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request) {
        String token = BearerTokenHeader.read(request);
        if (token == null) return;
        var input = new StaffTokenAuthenticationProvider.Bearer(token, request);
        var authenticated = authenticationManager.authenticate(input);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authenticated);
        SecurityContextHolder.setContext(context);
    }
}
