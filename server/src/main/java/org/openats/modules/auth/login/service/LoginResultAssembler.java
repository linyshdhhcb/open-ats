package org.openats.modules.auth.login.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.login.vo.LoginResultVO;
import org.openats.modules.auth.security.service.PasswordService;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.MenuItem;
import org.springframework.stereotype.Component;

/** 组装登录和刷新共用的展示资料，令牌由登录服务单独写入。 */
@Component
@RequiredArgsConstructor
public class LoginResultAssembler {
    private final EmployeeDirectory directory;
    private final EmployeeAccess access;
    private final LoginLogService logs;
    private final PasswordService passwords;

    LoginResultVO forLogin(EmployeeProfile current) {
        return assemble(current, access.withMenus(current).menus());
    }

    LoginResultVO forRefresh(LoginProfile profile) {
        var result = assemble(profile.account(), profile.menus());
        result.setIp(profile.principal().getIp());
        result.setUserAgent(profile.principal().getUserAgent());
        return result;
    }

    private LoginResultVO assemble(EmployeeProfile profile, List<MenuItem> menus) {
        var result = BeanCopyUtils.copy(profile, LoginResultVO.class);
        result.setUserType(UserTypeEnum.ADMIN_EMPLOYEE);
        result.setDepartmentName(directory.departmentName(profile.getDepartmentId()));
        if (profile.getAvatar() != null && !profile.getAvatar().isBlank()) {
            result.setAvatar("/support/file/avatar");
        }
        result.setMenuList(menus);

        var last = logs.queryLastByUserId(profile.getEmployeeId(), UserTypeEnum.ADMIN_EMPLOYEE, LoginLogResultEnum.LOGIN_SUCCESS);
        if (last != null) {
            result.setLastLoginIp(last.getLoginIp());
            result.setLastLoginIpRegion(last.getLoginIpRegion());
            result.setLastLoginTime(last.getCreateTime());
            result.setLastLoginUserAgent(last.getUserAgent());
        }
        result.setNeedUpdatePwdFlag(passwords.checkNeedChangePassword(UserTypeEnum.ADMIN_EMPLOYEE.getValue(), profile.getEmployeeId()));
        return result;
    }
}
