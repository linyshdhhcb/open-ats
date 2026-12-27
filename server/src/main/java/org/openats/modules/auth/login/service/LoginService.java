package org.openats.modules.auth.login.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.openats.common.constant.RedisKeyConstants;
import org.openats.common.constant.StringConstants;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.EnumUtils;
import org.openats.common.util.IpAddressUtils;
import org.openats.common.util.TextUtils;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.encryption.service.ApiEncryptService;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.captcha.vo.CaptchaVO;
import org.openats.modules.auth.history.entity.LoginLogEntity;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.login.dto.LoginDTO;
import org.openats.modules.auth.login.vo.LoginResultVO;
import org.openats.modules.auth.security.entity.LoginFailEntity;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.stereotype.Service;

/**
 * 登录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
@RequiredArgsConstructor
public class LoginService {
    private static final SecureRandom CODE_RANDOM = new SecureRandom();
    private static final String LOGIN_REJECTED = "登录名或密码错误！";

    private final EmployeeDirectory directory;
    private final EmployeeCredentials credentials;
    private final CaptchaService captchaService;
    private final LoginLogService loginLogService;
    private final LoginResultAssembler results;
    private final LoginAttemptService loginAttemptService;
    private final ApiEncryptService apiEncryptService;
    private final SecurityPolicy securityPolicy;
    private final LoginCodeSender loginCodes;
    private final RedisService redisService;
    private final StaffSessions sessions;

    /**
     * 获取验证码
     */
    public ApiResponse<CaptchaVO> getCaptcha() {
        return ApiResponse.ok(captchaService.generateCaptcha());
    }

    /**
     * 员工登录
     *
     * @return 返回用户登录信息
     */
    public ApiResponse<LoginResultVO> login(LoginDTO loginForm, String ip, String userAgent) {

        LoginDeviceEnum loginDeviceEnum = EnumUtils.getEnumByValue(loginForm.getLoginDevice(), LoginDeviceEnum.class);
        if (loginDeviceEnum == null) {
            return ApiResponse.userErrorParam("登录设备暂不支持！");
        }

        // 校验 图形验证码
        ApiResponse<String> checkCaptcha = captchaService.checkCaptcha(loginForm);
        if (!checkCaptcha.getOk()) {
            return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, checkCaptcha.getMsg());
        }

        // 验证登录名
        EmployeeProfile profile = directory.findByLoginName(loginForm.getLoginName());
        if (profile == null || profile.getEmployeeId() == null || profile.getEmployeeId() <= 0) {
            return ApiResponse.userErrorParam(LOGIN_REJECTED);
        }

        // 验证账号状态
        if (!Boolean.FALSE.equals(profile.getDeletedFlag())) {
            saveLoginLog(profile, ip, userAgent, "账号已删除", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            return ApiResponse.userErrorParam(LOGIN_REJECTED);
        }

        if (!Boolean.FALSE.equals(profile.getDisabledFlag())) {
            saveLoginLog(profile, ip, userAgent, "账号已禁用", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            return ApiResponse.userErrorParam(LOGIN_REJECTED);
        }

        // 解密前端加密的密码
        String requestPassword = apiEncryptService.decrypt(loginForm.getPassword());

        // 保存本次验证的完整记录。密码通过后再消费，不能误删重发的新验证码。
        String codeKey = null;
        String observedCode = null;
        if (securityPolicy.isTwoFactorLoginEnabled()) {
            codeKey = emailCodeKey(profile.getEmployeeId());
            observedCode = redisService.get(codeKey);
            if (observedCode == null || loginForm.getEmailCode() == null
                    || !observedCode.matches("[0-9]{4}_[0-9]+")
                    || !observedCode.substring(0, 4).equals(loginForm.getEmailCode().trim())) {
                return ApiResponse.userErrorParam(LOGIN_REJECTED);
            }
        }

        // 按照等保登录要求，进行登录失败次数校验
        ApiResponse<LoginFailEntity> loginFailEntityResponseDTO = loginAttemptService.checkLogin(profile.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE);
        if (!loginFailEntityResponseDTO.getOk()) {
            return ApiResponse.error(loginFailEntityResponseDTO);
        }
        // 密码错误
        if (!credentials.matchesPassword(profile.getEmployeeId(), requestPassword)) {
            // 记录登录失败
            saveLoginLog(profile, ip, userAgent, "密码错误", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            // 记录等级保护次数
            String msg = loginAttemptService.recordLoginFail(profile.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE, profile.getLoginName(), loginFailEntityResponseDTO.getData());
            return msg == null ? ApiResponse.userErrorParam(LOGIN_REJECTED) : ApiResponse.error(UserErrorCodeEnum.LOGIN_FAIL_WILL_LOCK, msg);
        }
        if (codeKey != null && !redisService.consumeIfEqual(codeKey, observedCode)) {
            return ApiResponse.userErrorParam(LOGIN_REJECTED);
        }

        // 复核凭据所属账号。有效的无角色员工也会得到空菜单，不能用菜单判断账号状态。
        EmployeeProfile current = directory.findById(profile.getEmployeeId());
        if (!StaffIdentityService.activeAccount(profile.getEmployeeId(), current)) {
            saveLoginLog(profile, ip, userAgent, "账号复核未通过", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            return ApiResponse.userErrorParam(LOGIN_REJECTED);
        }

        // 权限和登录资料读取成功后再签发，避免失败的登录替换同设备的有效会话。
        LoginResultVO loginResultVO = results.forLogin(current);
        loginAttemptService.removeLoginFail(current.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE);
        String token = sessions.issue(current.getEmployeeId(), loginDeviceEnum);

        //保存登录记录
        saveLoginLog(current, ip, userAgent, StringConstants.EMPTY, LoginLogResultEnum.LOGIN_SUCCESS, loginDeviceEnum);

        // 设置 token
        loginResultVO.setToken(token);

        return ApiResponse.ok(loginResultVO);
    }

    /** 仅使用本次认证的资料与菜单，令牌及请求元数据只写入响应。 */
    public ApiResponse<LoginResultVO> getLoginInfo(RequestUser user, String token, LoginProfile profile) {
        if (!validSession(user, token) || profile == null || profile.principal() != user
                || !StaffIdentityService.activeAccount(user.getUserId(), profile.account())) {
            return ApiResponse.error(UserErrorCodeEnum.LOGIN_STATE_INVALID);
        }
        LoginResultVO result = results.forRefresh(profile);
        result.setToken(token);
        return ApiResponse.ok(result);
    }

    private static boolean validSession(RequestUser user, String token) {
        return user != null && user.getUserType() == UserTypeEnum.ADMIN_EMPLOYEE
                && user.getUserId() != null && user.getUserId() > 0 && token != null && !token.isBlank();
    }

    /**
     * 退出登录
     */
    public ApiResponse<String> logout(RequestUser requestUser, String token) {
        if (!validSession(requestUser, token)) {
            return ApiResponse.error(UserErrorCodeEnum.LOGIN_STATE_INVALID);
        }
        sessions.logout(token);

        //保存登出日志
        LoginLogEntity loginEntity = LoginLogEntity.builder()
                .userId(requestUser.getUserId())
                .userType(requestUser.getUserType().getValue())
                .userName(requestUser.getUserName())
                .userAgent(requestUser.getUserAgent())
                .loginIp(requestUser.getIp())
                .loginIpRegion(IpAddressUtils.getRegion(requestUser.getIp()))
                .loginResult(LoginLogResultEnum.LOGIN_OUT.getValue())
                .createTime(LocalDateTime.now())
                .build();
        loginLogService.log(loginEntity);

        return ApiResponse.ok();
    }

    /**
     * 保存登录日志
     */
    private void saveLoginLog(EmployeeProfile profile, String ip, String userAgent, String remark, LoginLogResultEnum result, LoginDeviceEnum loginDeviceEnum) {
        LoginLogEntity loginEntity = LoginLogEntity.builder()
                .userId(profile.getEmployeeId())
                .userType(UserTypeEnum.ADMIN_EMPLOYEE.getValue())
                .userName(profile.getActualName())
                .userAgent(userAgent)
                .loginIp(ip)
                .loginIpRegion(IpAddressUtils.getRegion(ip))
                .remark(remark)
                .loginDevice(loginDeviceEnum.getDesc())
                .loginResult(result.getValue())
                .createTime(LocalDateTime.now())
                .build();
        loginLogService.log(loginEntity);
    }

    /**
     * 发送 邮箱 验证码
     */
    public ApiResponse<String> sendEmailCode(String loginName) {

        // 开启双因子登录
        if (!securityPolicy.isTwoFactorLoginEnabled()) {
            return ApiResponse.userErrorParam("无需使用邮箱验证码");
        }

        EmployeeProfile profile = directory.findByLoginName(loginName);
        if (profile == null || !Boolean.FALSE.equals(profile.getDeletedFlag())
                || !Boolean.FALSE.equals(profile.getDisabledFlag()) || TextUtils.isBlank(profile.getEmail())) {
            return ApiResponse.ok();
        }

        String key = emailCodeKey(profile.getEmployeeId());
        // 单独的 60 秒发送窗口，不随验证码消费而删除。
        if (!redisService.getLock(key + ":send", 60_000L)) {
            return ApiResponse.ok();
        }
        String code = String.format(Locale.ROOT, "%04d", CODE_RANDOM.nextInt(10_000));
        String stored = code + StringConstants.UNDERLINE + System.currentTimeMillis();
        redisService.set(key, stored, 300);
        boolean sent = false;
        try {
            ApiResponse<String> result = loginCodes.sendLoginCode(profile.getEmail(), code);
            sent = Boolean.TRUE.equals(result.getOk());
            return result;
        } finally {
            if (!sent) {
                redisService.consumeIfEqual(key, stored);
            }
        }
    }

    private String emailCodeKey(Long employeeId) {
        return redisService.generateRedisKey(RedisKeyConstants.Support.LOGIN_VERIFICATION_CODE,
                UserTypeEnum.ADMIN_EMPLOYEE.getValue() + RedisKeyConstants.SEPARATOR + employeeId);
    }
}
