package org.openats.infrastructure.security.authentication;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;

/** 认证、刷新和退出使用相同的请求头规则，不缓存原始令牌。 */
public final class BearerTokenHeader {
    private static final String PREFIX = "Bearer ";

    private BearerTokenHeader() {}

    public static String read(HttpServletRequest request) {
        var headers = request.getHeaders(HttpHeaders.AUTHORIZATION);
        if (!headers.hasMoreElements()) return null;
        String value = headers.nextElement();
        if (headers.hasMoreElements() || !value.regionMatches(true, 0, PREFIX, 0, PREFIX.length())
                || value.length() == PREFIX.length() || value.indexOf(',') >= 0) {
            throw new BadCredentialsException("请求凭据无效");
        }
        return value.substring(PREFIX.length());
    }
}
