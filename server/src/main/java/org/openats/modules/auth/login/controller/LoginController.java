package org.openats.modules.auth.login.controller;

import cn.hutool.extra.servlet.JakartaServletUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.constant.RequestHeaderConstants;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.authentication.BearerTokenHeader;
import org.openats.modules.auth.captcha.vo.CaptchaVO;
import org.openats.modules.auth.login.dto.LoginDTO;
import org.openats.modules.auth.login.service.LoginProfile;
import org.openats.modules.auth.login.service.LoginService;
import org.openats.modules.auth.login.vo.LoginResultVO;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.web.bind.annotation.*;

/**
 * 员工登录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_LOGIN)
public class LoginController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private LoginService loginService;

    @Resource
    private SecurityPolicy securityPolicy;

    @NoNeedLogin
    @PostMapping("/login")
    @Operation(summary = "登录 ")
    public ApiResponse<LoginResultVO> login(@Valid @RequestBody LoginDTO loginForm, HttpServletRequest request) {
        String ip = JakartaServletUtil.getClientIP(request);
        String userAgent = JakartaServletUtil.getHeaderIgnoreCase(request, RequestHeaderConstants.USER_AGENT);
        return loginService.login(loginForm, ip, userAgent);
    }

    @GetMapping(LoginProfile.PATH)
    @Operation(summary = "获取登录结果信息  ")
    public ApiResponse<LoginResultVO> getLoginInfo(HttpServletRequest request) {
        return loginService.getLoginInfo(identity.currentStaff(), BearerTokenHeader.read(request),
                LoginProfile.take(request));
    }

    @Operation(summary = "退出登录  ")
    @GetMapping("/login/logout")
    public ApiResponse<String> logout(HttpServletRequest request) {
        return loginService.logout(identity.currentStaff(), BearerTokenHeader.read(request));
    }

    @Operation(summary = "获取验证码  ")
    @GetMapping("/login/getCaptcha")
    @NoNeedLogin
    public ApiResponse<CaptchaVO> getCaptcha() {
        return loginService.getCaptcha();
    }

    @NoNeedLogin
    @GetMapping("/login/sendEmailCode/{loginName}")
    @Operation(summary = "获取邮箱登录验证码 ")
    public ApiResponse<String> sendEmailCode(@PathVariable String loginName) {
        return loginService.sendEmailCode(loginName);
    }

    @NoNeedLogin
    @GetMapping("/login/getTwoFactorLoginFlag")
    @Operation(summary = "获取双因子登录标识 ")
    public ApiResponse<Boolean> getTwoFactorLoginFlag() {
        // 双因子登录
        boolean twoFactorLoginEnabled = securityPolicy.isTwoFactorLoginEnabled();
        return ApiResponse.ok(twoFactorLoginEnabled);
    }
}
