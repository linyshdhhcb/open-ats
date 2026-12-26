package org.openats.modules.auth.interceptor;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.exception.SaTokenException;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.strategy.SaAnnotationStrategy;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.RequestContext;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.HttpResponseUtils;
import org.openats.modules.auth.login.model.SessionEmployee;
import org.openats.modules.auth.login.service.LoginService;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * admin 拦截器
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Component
@Slf4j
public class StaffSessionInterceptor implements HandlerInterceptor {

    @Resource
    private LoginService loginService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

        // OPTIONS请求直接return
        if (HttpMethod.OPTIONS.toString().equals(request.getMethod())) {
            response.setStatus(HttpStatus.NO_CONTENT.value());
            return false;
        }

        boolean isHandler = handler instanceof HandlerMethod;
        if (!isHandler) {
            return true;
        }

        try {
            // --------------- 第一步： 根据token 获取用户 ---------------

            String tokenValue = StpUtil.getTokenValue();
            String loginId = (String) StpUtil.getLoginIdByToken(tokenValue);
            SessionEmployee requestEmployee = loginService.getLoginEmployee(loginId, request);

            // --------------- 第二步： 校验 登录 ---------------

            Method method = ((HandlerMethod) handler).getMethod();
            NoNeedLogin noNeedLogin = ((HandlerMethod) handler).getMethodAnnotation(NoNeedLogin.class);
            if (noNeedLogin != null) {
                updateActiveTimeout(requestEmployee);
                RequestContext.setRequestUser(requestEmployee);
                return true;
            }

            if (requestEmployee == null) {
                HttpResponseUtils.write(response, ApiResponse.error(UserErrorCodeEnum.LOGIN_STATE_INVALID));
                return false;
            }

            // 更新活跃
            updateActiveTimeout(requestEmployee);

            // --------------- 第三步： 校验 权限 ---------------

            RequestContext.setRequestUser(requestEmployee);
            if (SaAnnotationStrategy.instance.isAnnotationPresent.apply(method, SaIgnore.class)) {
                return true;
            }

            // 如果是超级管理员的话，不需要校验权限
            if (requestEmployee.getAdministratorFlag()) {
                return true;
            }

            SaAnnotationStrategy.instance.checkMethodAnnotation.accept(method);

        } catch (SaTokenException e) {
            /*
             * sa-token 异常状态码
             * 具体请看： https://sa-token.cc/doc.html#/fun/exception-code
             */
            int code = e.getCode();
            if (code == 11041 || code == 11051) {
                HttpResponseUtils.write(response, ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION));
            } else if (code == 11016) {
                HttpResponseUtils.write(response, ApiResponse.error(UserErrorCodeEnum.LOGIN_ACTIVE_TIMEOUT));
            } else if (code >= 11011 && code <= 11015) {
                HttpResponseUtils.write(response, ApiResponse.error(UserErrorCodeEnum.LOGIN_STATE_INVALID));
            } else {
                HttpResponseUtils.write(response, ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR));
            }
            return false;
        } catch (Throwable e) {
            HttpResponseUtils.write(response, ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR));
            log.error(e.getMessage(), e);
            return false;
        }

        // 通过验证
        return true;
    }

    /**
     * 更新活跃时间
     */
    private void updateActiveTimeout(SessionEmployee requestEmployee) {
        if (requestEmployee == null) {
            return;
        }
        StpUtil.updateLastActiveToNow();
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 清除上下文
        RequestContext.remove();
    }
}