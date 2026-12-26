package org.openats.modules.auth.security.service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.commons.lang3.RandomStringUtils;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.TextUtils;
import org.openats.modules.auth.security.entity.PasswordLogEntity;
import org.openats.modules.auth.security.mapper.PasswordLogMapper;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 三级等保 密码 相关
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
public class PasswordService implements EmployeePasswords {

    /**
     * 密码长度8-20位且包含大小写字母、数字、特殊符号三种及以上组合
     */
    public static final String PASSWORD_PATTERN = "^(?![a-zA-Z]+$)(?![A-Z0-9]+$)(?![A-Z\\W_!@#$%^&*`~()-+=]+$)(?![a-z0-9]+$)(?![a-z\\W_!@#$%^&*`~()-+=]+$)(?![0-9\\W_!@#$%^&*`~()-+=]+$)[a-zA-Z0-9\\W_!@#$%^&*`~()-+=]*$";

    public static final String PASSWORD_FORMAT_MSG = "密码必须为长度8-20位且必须包含大小写字母、数字、特殊符号（如：@#$%^&*()_+-=）等三种字符";

    private static final int PASSWORD_LENGTH = 8;

    @Resource
    private PasswordLogMapper passwordLogMapper;

    @Resource
    private SecurityPolicy securityPolicy;

    static Argon2PasswordEncoder ARGON2_PASSWORD_ENCODER = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    /**
     * 校验密码复杂度
     */
    public ApiResponse<String> validatePasswordComplexity(String password) {

        if (TextUtils.isEmpty(password)) {
            return ApiResponse.userErrorParam(PASSWORD_FORMAT_MSG);
        }

        // 密码长度必须大于等于8位
        if (password.length() < PASSWORD_LENGTH) {
            return ApiResponse.userErrorParam(PASSWORD_FORMAT_MSG);
        }

        // 无需校验 密码复杂度
        if (!securityPolicy.isPasswordComplexityEnabled()) {
            return ApiResponse.ok();
        }

        if (!password.matches(PASSWORD_PATTERN)) {
            return ApiResponse.userErrorParam(PASSWORD_FORMAT_MSG);
        }

        return ApiResponse.ok();
    }

    /**
     * 校验密码重复次数
     */
    public ApiResponse<String> validatePasswordRepeatTimes(RequestUser requestUser, String newPassword) {

        // 密码重复次数小于1  无需校验
        if (securityPolicy.getRegularChangePasswordNotAllowRepeatTimes() < 1) {
            return ApiResponse.ok();
        }

        // 检查最近几次是否有重复密码
        List<String> oldPasswords = passwordLogMapper.selectOldPassword(requestUser.getUserType().getValue(), requestUser.getUserId(), securityPolicy.getRegularChangePasswordNotAllowRepeatTimes());
        boolean isDuplicate = oldPasswords.stream().anyMatch(oldPassword -> ARGON2_PASSWORD_ENCODER.matches(newPassword, oldPassword));
        if (isDuplicate) {
            return ApiResponse.userErrorParam(String.format("与前%d个历史密码重复，请换个密码!", securityPolicy.getRegularChangePasswordNotAllowRepeatTimes()));
        }

        return ApiResponse.ok();
    }

    /**
     * 随机生成密码
     */
    public String randomPassword() {
        // 未开启密码复杂度，则由8为数字构成
        if (!securityPolicy.isPasswordComplexityEnabled()) {
            return RandomStringUtils.randomNumeric(PASSWORD_LENGTH);
        }

        // 3位大写字母，2位数字，2位小写字母 + 1位特殊符号
        return RandomStringUtils.randomAlphabetic(3).toUpperCase()
                + RandomStringUtils.randomNumeric(2)
                + RandomStringUtils.randomAlphabetic(2).toLowerCase()
                + (ThreadLocalRandom.current().nextBoolean() ? "#" : "@");
    }

    /**
     * 保存修改密码
     */
    public void saveUserChangePasswordLog(RequestUser requestUser, String newPassword, String oldPassword) {

        PasswordLogEntity passwordLogEntity = new PasswordLogEntity();
        passwordLogEntity.setNewPassword(newPassword);
        passwordLogEntity.setOldPassword(oldPassword);
        passwordLogEntity.setUserId(requestUser.getUserId());
        passwordLogEntity.setUserType(requestUser.getUserType().getValue());
        passwordLogMapper.insert(passwordLogEntity);
    }

    /**
     * 检查是否需要修改密码
     */
    public boolean checkNeedChangePassword(Integer userType, Long userId) {

        if (securityPolicy.getRegularChangePasswordDays() < 1) {
            return false;
        }

        PasswordLogEntity passwordLogEntity = passwordLogMapper.selectLastByUserTypeAndUserId(userType, userId);
        if (passwordLogEntity == null) {
            return false;
        }

        LocalDateTime nextUpdateTime = passwordLogEntity.getCreateTime().plusDays(securityPolicy.getRegularChangePasswordDays());
        return nextUpdateTime.isBefore(LocalDateTime.now());
    }

    /**
     * 获取 加密后 的密码
     */
    public static String getEncryptPwd(String password) {
        return ARGON2_PASSWORD_ENCODER.encode(password);
    }

    /**
     * 校验密码是否匹配
     */
    public static Boolean matchesPwd(String password, String encodedPassword) {
        return ARGON2_PASSWORD_ENCODER.matches(password, encodedPassword);
    }

    @Override
    public String encode(String saltedPassword) {
        return getEncryptPwd(saltedPassword);
    }

    @Override
    public boolean matches(String saltedPassword, String encoded) {
        return matchesPwd(saltedPassword, encoded);
    }
}
