package org.openats.modules.auth.login.cache;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.constant.StaffCacheConstants;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.UserPermission;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.auth.login.model.SessionEmployee;
import org.openats.modules.file.api.AvatarUrls;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 登录资料和权限缓存
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class LoginCache {

    @Resource
    private AvatarUrls avatarUrls;

    @Resource
    private EmployeeDirectory directory;

    @Resource
    private EmployeeAccess access;

    /**
     * 获取请求用户信息
     */
    @Cacheable(StaffCacheConstants.Login.REQUEST_EMPLOYEE)
    public SessionEmployee getRequestEmployee(Long requestEmployeeId ) {
        if (requestEmployeeId == null) {
            return null;
        }
        // 员工基本信息
        EmployeeProfile profile = directory.findById(requestEmployeeId);
        if (profile == null || Boolean.TRUE.equals(profile.getDisabledFlag())
                || Boolean.TRUE.equals(profile.getDeletedFlag())) {
            return null;
        }

        return this.loadLoginInfo(profile);
    }

    /**
     * 获取登录的用户信息
     */
    @CachePut(value = StaffCacheConstants.Login.REQUEST_EMPLOYEE, key = "#profile.employeeId")
    public SessionEmployee loadLoginInfo(EmployeeProfile profile) {
        // 基础信息
        SessionEmployee requestEmployee = BeanCopyUtils.copy(profile, SessionEmployee.class);
        requestEmployee.setUserType(UserTypeEnum.ADMIN_EMPLOYEE);

        // 部门信息
        requestEmployee.setDepartmentName(directory.departmentName(profile.getDepartmentId()));

        // 头像信息
        String avatar = profile.getAvatar();
        if (StringUtils.isNotBlank(avatar)) {
            ApiResponse<String> getFileUrl = avatarUrls.getFileUrl(avatar);
            if (BooleanUtils.isTrue(getFileUrl.getOk())) {
                requestEmployee.setAvatar(getFileUrl.getData());
            }
        }
        return requestEmployee;
    }

    /**
     * 获取用户的权限（包含 角色列表、权限列表）
     */
    @Cacheable(StaffCacheConstants.Login.USER_PERMISSION)
    public UserPermission getUserPermission(Long employeeId) {
        if(null == employeeId){
            return null;
        }

        return this.loadUserPermission(employeeId);
    }

    /**
     * 获取用户的权限（包含 角色列表、权限列表）
     */
    @CachePut(StaffCacheConstants.Login.USER_PERMISSION)
    public UserPermission loadUserPermission(Long employeeId) {
        UserPermission userPermission = new UserPermission();
        var grants = access.forEmployee(employeeId);
        userPermission.setRoleList(new ArrayList<>(grants.roleCodes()));
        userPermission.setPermissionList(new ArrayList<>(grants.permissions()));
        return userPermission;
    }

    /**
     * 清除用户权限
     */
    @CacheEvict(value = StaffCacheConstants.Login.USER_PERMISSION)
    public void clearUserPermission(Long employeeId) {

    }

    /**
     * 清除用户登录信息
     */
    @CacheEvict(value = StaffCacheConstants.Login.REQUEST_EMPLOYEE)
    public void clearUserLoginInfo(Long employeeId) {

    }

}
