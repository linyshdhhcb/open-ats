package org.openats.modules.auth.login.service;

import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.extra.servlet.JakartaServletUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.constant.RedisKeyConstants;
import org.openats.common.constant.RequestHeaderConstants;
import org.openats.common.constant.StringConstants;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.RequestUser;
import org.openats.common.model.UserPermission;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.EnumUtils;
import org.openats.common.util.IpAddressUtils;
import org.openats.common.util.TextUtils;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.encryption.service.ApiEncryptService;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.captcha.vo.CaptchaVO;
import org.openats.modules.auth.history.entity.LoginLogEntity;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.history.vo.LoginLogVO;
import org.openats.modules.auth.login.cache.LoginCache;
import org.openats.modules.auth.login.dto.LoginDTO;
import org.openats.modules.auth.login.model.SessionEmployee;
import org.openats.modules.auth.login.vo.LoginResultVO;
import org.openats.modules.auth.security.entity.LoginFailEntity;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.auth.security.service.PasswordService;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.organization.api.EmployeeChanged;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 登录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class LoginService implements StpInterface {

    @Resource
    private EmployeeDirectory directory;

    @Resource
    private EmployeeCredentials credentials;

    @Resource
    private CaptchaService captchaService;

    @Resource
    private LoginLogService loginLogService;

    @Resource
    private EmployeeAccess access;

    @Resource
    private LoginAttemptService loginAttemptService;

    @Resource
    private PasswordService protectPasswordService;

    @Resource
    private ApiEncryptService apiEncryptService;

    @Resource
    private SecurityPolicy securityPolicy;

    @Resource
    private LoginCodeSender loginCodes;

    @Resource
    private RedisService redisService;

    @Resource
    private LoginCache loginCache;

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
        if (null == profile) {
            return ApiResponse.userErrorParam("登录名或密码错误！");
        }

        // 验证账号状态
        if (profile.getDeletedFlag()) {
            saveLoginLog(profile, ip, userAgent, "账号已删除", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            return ApiResponse.userErrorParam("您的账号已被删除,请联系工作人员！");
        }

        if (profile.getDisabledFlag()) {
            saveLoginLog(profile, ip, userAgent, "账号已禁用", LoginLogResultEnum.LOGIN_FAIL, loginDeviceEnum);
            return ApiResponse.userErrorParam("您的账号已被禁用,请联系工作人员！");
        }

        // 解密前端加密的密码
        String requestPassword = apiEncryptService.decrypt(loginForm.getPassword());

        // 校验双因子登录
        ApiResponse<String> validateEmailCode = validateEmailCode(loginForm, profile);
        if (!validateEmailCode.getOk()) {
            return ApiResponse.error(validateEmailCode);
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
            return msg == null ? ApiResponse.userErrorParam("登录名或密码错误！") : ApiResponse.error(UserErrorCodeEnum.LOGIN_FAIL_WILL_LOCK, msg);
        }
        String saTokenLoginId = UserTypeEnum.ADMIN_EMPLOYEE.getValue() + StringConstants.COLON + profile.getEmployeeId();
        // 登录
        StpUtil.login(saTokenLoginId, String.valueOf(loginDeviceEnum.getDesc()));
        // 移除邮箱验证码
        deleteEmailCode(profile.getEmployeeId());

        // 获取员工信息
        SessionEmployee requestEmployee = loginCache.loadLoginInfo(profile);

        // 移除登录失败
        loginAttemptService.removeLoginFail(profile.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE);

        // 获取登录结果信息
        String token = StpUtil.getTokenValue();
        LoginResultVO loginResultVO = getLoginResult(requestEmployee, token);

        //保存登录记录
        saveLoginLog(profile, ip, userAgent, StringConstants.EMPTY, LoginLogResultEnum.LOGIN_SUCCESS, loginDeviceEnum);

        // 设置 token
        loginResultVO.setToken(token);

        // 更新用户权限
        loginCache.loadUserPermission(profile.getEmployeeId());

        return ApiResponse.ok(loginResultVO);
    }

    /**
     * 获取登录结果信息
     */
    public LoginResultVO getLoginResult(SessionEmployee requestEmployee, String token) {

        // 基础信息
        LoginResultVO loginResultVO = BeanCopyUtils.copy(requestEmployee, LoginResultVO.class);

        // 前端菜单和功能点清单
        loginResultVO.setMenuList(access.forEmployee(requestEmployee.getEmployeeId()).menus());

        // 上次登录信息
        LoginLogVO loginLogVO = loginLogService.queryLastByUserId(requestEmployee.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS);
        if (loginLogVO != null) {
            loginResultVO.setLastLoginIp(loginLogVO.getLoginIp());
            loginResultVO.setLastLoginIpRegion(loginLogVO.getLoginIpRegion());
            loginResultVO.setLastLoginTime(loginLogVO.getCreateTime());
            loginResultVO.setLastLoginUserAgent(loginLogVO.getUserAgent());
        }

        // 是否需要强制修改密码
        boolean needChangePasswordFlag = protectPasswordService.checkNeedChangePassword(requestEmployee.getUserType().getValue(), requestEmployee.getUserId());
        loginResultVO.setNeedUpdatePwdFlag(needChangePasswordFlag);

        return loginResultVO;
    }

    /**
     * 根据登录token 获取员请求工信息
     */
    public SessionEmployee getLoginEmployee(String loginId, HttpServletRequest request) {
        if (loginId == null) {
            return null;
        }

        Long requestEmployeeId = getEmployeeIdByLoginId(loginId);
        if (requestEmployeeId == null) {
            return null;
        }

        SessionEmployee requestEmployee = loginCache.getRequestEmployee(requestEmployeeId);

        if (requestEmployee == null) {
            return null;
        }
        // 更新请求ip和user agent
        requestEmployee.setUserAgent(JakartaServletUtil.getHeaderIgnoreCase(request, RequestHeaderConstants.USER_AGENT));
        requestEmployee.setIp(JakartaServletUtil.getClientIP(request));

        return requestEmployee;
    }

    /**
     * 根据 loginId 获取 员工id
     */
    Long getEmployeeIdByLoginId(String loginId) {

        if (loginId == null) {
            return null;
        }

        try {
            String prefix = UserTypeEnum.ADMIN_EMPLOYEE.getValue() + StringConstants.COLON;
            if (!loginId.startsWith(prefix)) {
                return null;
            }
            String employeeIdStr = loginId.substring(prefix.length());
            long id = Long.parseLong(employeeIdStr);
            return id > 0 ? id : null;
        } catch (Exception e) {
            // 未识别的登录标识不得映射为员工。
            return null;
        }
    }

    /**
     * 退出登录
     */
    public ApiResponse<String> logout(RequestUser requestUser) {

        // sa token 登出
        StpUtil.logout();

        // 清除用户登录信息缓存和权限信息
        this.clearLoginEmployeeCache(requestUser.getUserId());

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

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Long employeeId = this.getEmployeeIdByLoginId((String) loginId);
        if (employeeId == null) {
            return Collections.emptyList();
        }

        UserPermission userPermission = loginCache.getUserPermission(employeeId);
        return userPermission.getPermissionList();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Long employeeId = this.getEmployeeIdByLoginId((String) loginId);
        if (employeeId == null) {
            return Collections.emptyList();
        }

        UserPermission userPermission = loginCache.getUserPermission(employeeId);
        return userPermission.getRoleList();
    }

    /**
     * 发送 邮箱 验证码
     */
    public ApiResponse<String> sendEmailCode(String loginName) {

        // 开启双因子登录
        if (!securityPolicy.isTwoFactorLoginEnabled()) {
            return ApiResponse.userErrorParam("无需使用邮箱验证码");
        }

        // 验证登录名
        EmployeeProfile profile = directory.findByLoginName(loginName);
        if (null == profile) {
            return ApiResponse.ok();
        }

        // 验证账号状态
        if (profile.getDeletedFlag()) {
            return ApiResponse.userErrorParam("您的账号已被删除,请联系工作人员！");
        }

        if (profile.getDisabledFlag()) {
            return ApiResponse.userErrorParam("您的账号已被禁用,请联系工作人员！");
        }

        String mail = profile.getEmail();
        if (TextUtils.isBlank(mail)) {
            return ApiResponse.userErrorParam("您暂未配置邮箱地址，请联系管理员配置邮箱");
        }

        // 校验验证码发送时间，60秒内不能重复发生
        String redisVerificationCodeKey = redisService.generateRedisKey(RedisKeyConstants.Support.LOGIN_VERIFICATION_CODE, UserTypeEnum.ADMIN_EMPLOYEE.getValue() + RedisKeyConstants.SEPARATOR + profile.getEmployeeId());
        String emailCode = redisService.get(redisVerificationCodeKey);
        long sendCodeTimeMills = -1;
        if (!TextUtils.isEmpty(emailCode)) {
            sendCodeTimeMills = NumberUtil.parseLong(emailCode.split(StringConstants.UNDERLINE)[1]);
        }

        if (System.currentTimeMillis() - sendCodeTimeMills < 60 * 1000) {
            return ApiResponse.userErrorParam("邮箱验证码已发送，一分钟内请勿重复发送");
        }

        //生成验证码
        long currentTimeMillis = System.currentTimeMillis();
        String verificationCode = RandomUtil.randomNumbers(4);
        redisService.set(redisVerificationCodeKey, verificationCode + StringConstants.UNDERLINE + currentTimeMillis, 300);

        // 发送邮件验证码
        return loginCodes.sendLoginCode(profile.getEmail(), verificationCode);
    }

    /**
     * 校验邮箱验证码
     */
    private ApiResponse<String> validateEmailCode(LoginDTO loginForm, EmployeeProfile profile) {
        // 未开启双因子登录
        if (!securityPolicy.isTwoFactorLoginEnabled()) {
            return ApiResponse.ok();
        }

        if (TextUtils.isEmpty(loginForm.getEmailCode())) {
            return ApiResponse.userErrorParam("请输入邮箱验证码");
        }

        // 校验验证码
        String redisVerificationCodeKey = redisService.generateRedisKey(RedisKeyConstants.Support.LOGIN_VERIFICATION_CODE, UserTypeEnum.ADMIN_EMPLOYEE.getValue() + RedisKeyConstants.SEPARATOR + profile.getEmployeeId());
        String emailCode = redisService.get(redisVerificationCodeKey);
        if (TextUtils.isEmpty(emailCode)) {
            return ApiResponse.userErrorParam("邮箱验证码已失效，请重新发送");
        }

        if (!emailCode.split(StringConstants.UNDERLINE)[0].equals(loginForm.getEmailCode().trim())) {
            return ApiResponse.userErrorParam("邮箱验证码错误，请重新填写");
        }

        return ApiResponse.ok();
    }

    /**
     * 移除邮箱验证码
     */
    private void deleteEmailCode(Long employeeId) {
        String redisVerificationCodeKey = redisService.generateRedisKey(RedisKeyConstants.Support.LOGIN_VERIFICATION_CODE, UserTypeEnum.ADMIN_EMPLOYEE.getValue() + RedisKeyConstants.SEPARATOR + employeeId);
        redisService.delete(redisVerificationCodeKey);
    }

    public void clearLoginEmployeeCache(Long employeeId) {
        loginCache.clearUserPermission(employeeId);
        loginCache.clearUserLoginInfo(employeeId);
    }

    @TransactionalEventListener(fallbackExecution = true)
    public void onEmployeeChanged(EmployeeChanged change) {
        clearLoginEmployeeCache(change.employeeId());
        if (change.revokeSessions()) {
            StpUtil.logout(UserTypeEnum.ADMIN_EMPLOYEE.getValue() + StringConstants.COLON + change.employeeId());
        }
    }
}
