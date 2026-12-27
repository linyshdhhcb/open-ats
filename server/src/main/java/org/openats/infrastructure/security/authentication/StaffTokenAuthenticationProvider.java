package org.openats.infrastructure.security.authentication;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.infrastructure.security.session.StaffSessions;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;

/** 先验证服务端会话，再从当前员工状态和授权构造身份。 */
@RequiredArgsConstructor
public final class StaffTokenAuthenticationProvider implements AuthenticationProvider {
    private final StaffSessions sessions;
    private final StaffIdentityLoader identities;

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (!(authentication instanceof Bearer bearer)) return null;
        try {
            long id = sessions.authenticate(bearer.token);
            Authentication verified = identities.load(id, bearer.request);
            if (verified == null || !verified.isAuthenticated()
                    || !(verified.getPrincipal() instanceof StaffPrincipal user) || user.getUserId() != id) {
                throw new AuthenticationServiceException("身份加载结果不一致");
            }
            return verified;
        } catch (DisabledException unavailable) {
            sessions.logout(bearer.token);
            throw unavailable;
        } finally {
            bearer.eraseCredentials();
        }
    }

    @Override
    public boolean supports(Class<?> type) {
        return type == Bearer.class;
    }

    /** 原始票据只在进入认证器时短暂存在，不作为主体或请求详情。 */
    static final class Bearer extends AbstractAuthenticationToken {
        private String token;
        private transient HttpServletRequest request;

        Bearer(String token, HttpServletRequest request) {
            super(List.of());
            this.token = token;
            this.request = request;
        }

        @Override
        public Object getPrincipal() {
            return null;
        }

        @Override
        public Object getCredentials() {
            return token;
        }

        @Override
        public void eraseCredentials() {
            super.eraseCredentials();
            token = null;
            request = null;
        }
    }
}
