package org.openats.infrastructure.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.exception.ErrorCode;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.HttpResponseUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/** 过滤链和 MVC 共用 HTTP 200 + ApiResponse 响应，异常消息只留在服务端。 */
public final class StaffSecurityErrors implements AuthenticationEntryPoint, AccessDeniedHandler {
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) {
        write(response, ex);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) {
        write(response, ex);
    }

    public static void write(HttpServletResponse response, RuntimeException failure) {
        // 已经开始传输的文件不能再追加错误 JSON。
        if (response.isCommitted()) return;
        HttpResponseUtils.write(response, ApiResponse.error(codeFor(failure)));
    }

    private static ErrorCode codeFor(RuntimeException failure) {
        if (failure instanceof AccessDeniedException) return UserErrorCodeEnum.NO_PERMISSION;
        if (failure instanceof CredentialsExpiredException) return UserErrorCodeEnum.LOGIN_ACTIVE_TIMEOUT;
        if (failure instanceof DisabledException) return UserErrorCodeEnum.USER_STATUS_ERROR;
        if (failure instanceof AuthenticationServiceException) return SystemErrorCodeEnum.SYSTEM_ERROR;
        if (failure instanceof AuthenticationException) return UserErrorCodeEnum.LOGIN_STATE_INVALID;
        return SystemErrorCodeEnum.SYSTEM_ERROR;
    }
}
