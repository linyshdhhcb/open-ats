package org.openats.modules.auth.security.service;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.auth.security.dto.LoginFailQueryDTO;
import org.openats.modules.auth.security.entity.LoginFailEntity;
import org.openats.modules.auth.security.mapper.LoginFailMapper;
import org.openats.modules.auth.security.vo.LoginFailVO;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.stereotype.Service;

/**
 * 三级等保 登录 相关
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
public class LoginAttemptService {

    private static final String LOGIN_LOCK_MSG = "您已连续登录失败%s次，账号锁定%s分钟，解锁时间为：%s，请您耐心等待！";

    private static final String LOGIN_FAIL_MSG = "登录名或密码错误！连续登录失败%s次，账号将锁定%s分钟！您还可以再尝试%s次！";

    @Resource
    private SecurityPolicy securityPolicy;

    @Resource
    private LoginFailMapper loginFailMapper;

    /**
     * 检查是否可以登录
     *
     * @param userId
     * @param userType
     * @return
     */
    public ApiResponse<LoginFailEntity> checkLogin(Long userId, UserTypeEnum userType) {

        // 若登录最大失败次数小于1，无需校验
        if (securityPolicy.getLoginFailMaxTimes() < 1) {
            return ApiResponse.ok();
        }

        LoginFailEntity loginFailEntity = loginFailMapper.selectByUserIdAndUserType(userId, userType.getValue());
        if (loginFailEntity == null) {
            return ApiResponse.ok();
        }

        // 校验登录失败次数
        if (loginFailEntity.getLoginFailCount() < securityPolicy.getLoginFailMaxTimes()) {
            return ApiResponse.ok(loginFailEntity);
        }

        // 校验是否锁定
        if (loginFailEntity.getLoginLockBeginTime() == null) {
            return ApiResponse.ok(loginFailEntity);
        }

        // 校验锁定时长
        if (loginFailEntity.getLoginLockBeginTime().plusSeconds(securityPolicy.getLoginFailLockSeconds()).isBefore(LocalDateTime.now())) {
            // 过了锁定时间
            return ApiResponse.ok(loginFailEntity);
        }

        LocalDateTime unlockTime = loginFailEntity.getLoginLockBeginTime().plusSeconds(securityPolicy.getLoginFailLockSeconds());
        return ApiResponse.error(UserErrorCodeEnum.LOGIN_FAIL_LOCK, String.format(LOGIN_LOCK_MSG, loginFailEntity.getLoginFailCount(), securityPolicy.getLoginFailLockSeconds() / 60, LocalDateTimeUtil.formatNormal(unlockTime)));
    }

    /**
     * 登录失败后记录
     *
     * @param userId
     * @param userType
     * @param loginFailEntity
     */
    public String recordLoginFail(Long userId, UserTypeEnum userType, String loginName, LoginFailEntity loginFailEntity) {

        // 若登录最大失败次数小于1，无需记录
        if (securityPolicy.getLoginFailMaxTimes() < 1) {
            return null;
        }

        // 登录失败
        int loginFailCount = loginFailEntity == null ? 1 : loginFailEntity.getLoginFailCount() + 1;
        boolean lockFlag = loginFailCount >= securityPolicy.getLoginFailMaxTimes();
        LocalDateTime lockBeginTime = lockFlag ? LocalDateTime.now() : null;

        if (loginFailEntity == null) {
            loginFailEntity = LoginFailEntity.builder()
                    .userId(userId)
                    .userType(userType.getValue())
                    .loginName(loginName)
                    .loginFailCount(loginFailCount)
                    .lockFlag(lockFlag)
                    .loginLockBeginTime(lockBeginTime)
                    .build();
            loginFailMapper.insert(loginFailEntity);
        } else {
            loginFailEntity.setLoginLockBeginTime(lockBeginTime);
            loginFailEntity.setLoginFailCount(loginFailCount);
            loginFailEntity.setLockFlag(lockFlag);
            loginFailEntity.setLoginName(loginName);
            loginFailMapper.updateById(loginFailEntity);
        }

        // 提示信息
        if (lockFlag) {
            LocalDateTime unlockTime = loginFailEntity.getLoginLockBeginTime().plusSeconds(securityPolicy.getLoginFailLockSeconds());
            return String.format(LOGIN_LOCK_MSG, loginFailEntity.getLoginFailCount(), securityPolicy.getLoginFailLockSeconds() / 60, LocalDateTimeUtil.formatNormal(unlockTime));
        } else {
            return String.format(LOGIN_FAIL_MSG, securityPolicy.getLoginFailMaxTimes(), securityPolicy.getLoginFailLockSeconds() / 60, securityPolicy.getLoginFailMaxTimes() - loginFailEntity.getLoginFailCount());
        }
    }

    /**
     * 清除登录失败
     *
     * @param userId
     * @param userType
     */
    public void removeLoginFail(Long userId, UserTypeEnum userType) {

        // 若登录最大失败次数小于1，无需校验
        if (securityPolicy.getLoginFailMaxTimes() < 1) {
            return;
        }

        loginFailMapper.deleteByUserIdAndUserType(userId, userType.getValue());
    }

    /**
     * 分页查询
     *
     * @param queryForm
     * @return
     */
    public PageResult<LoginFailVO> queryPage(LoginFailQueryDTO queryForm) {
        Page<?> page = PageQueryUtils.convert2PageQuery(queryForm);
        List<LoginFailVO> list = loginFailMapper.queryPage(page, queryForm);
        return PageQueryUtils.convert2PageResult(page, list);
    }

    /**
     * 批量删除
     *
     * @param idList
     * @return
     */
    public ApiResponse<String> batchDelete(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return ApiResponse.ok();
        }

        loginFailMapper.deleteBatchIds(idList);
        return ApiResponse.ok();
    }

}
;