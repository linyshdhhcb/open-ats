package org.openats.modules.permission.role.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Objects;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.permission.role.dto.RoleCreateDTO;
import org.openats.modules.permission.role.dto.RoleUpdateDTO;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.role.vo.AssignableRoleVO;
import org.openats.modules.permission.role.vo.RoleVO;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class RoleService {

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private RoleMenuMapper roleMenuMapper;

    @Resource
    private RoleEmployeeMapper roleEmployeeMapper;

    @Resource
    private RoleGrantGuard grants;

    /**
     * 新增添加角色
     */
    public ApiResponse<String> addRole(RoleCreateDTO roleAddForm) {
        RoleEntity existRoleEntity = roleMapper.getByRoleName(roleAddForm.getRoleName());
        if (null != existRoleEntity) {
            return ApiResponse.userErrorParam("角色名称重复");
        }

        existRoleEntity = roleMapper.getByRoleCode(roleAddForm.getRoleCode());
        if (null != existRoleEntity) {
            return ApiResponse.userErrorParam("角色编码重复，重复的角色为：" + existRoleEntity.getRoleName());
        }

        RoleEntity roleEntity = BeanCopyUtils.copy(roleAddForm, RoleEntity.class);
        roleMapper.insert(roleEntity);
        return ApiResponse.ok();
    }

    /**
     * 根据角色id 删除
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> deleteRole(Long roleId) {
        // Keep the empty-membership check atomic with role assignments.
        grants.lock();
        grants.requireAction("system:role:delete");
        RoleEntity roleEntity = roleMapper.selectById(roleId);
        if (null == roleEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        // 当没有员工绑定这个角色时才可以删除
        Integer exists = roleEmployeeMapper.existsByRoleId(roleId);
        if (exists != null) {
            return ApiResponse.error(UserErrorCodeEnum.ALREADY_EXIST, "该角色下存在员工，无法删除");
        }
        roleMapper.deleteById(roleId);
        roleMenuMapper.deleteByRoleId(roleId);
        roleEmployeeMapper.deleteByRoleId(roleId);
        return ApiResponse.ok();
    }

    /**
     * 更新角色
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> updateRole(RoleUpdateDTO roleUpdateForm) {
        grants.lock();
        grants.requireAction("system:role:update");
        RoleEntity stored = roleMapper.selectById(roleUpdateForm.getRoleId());
        if (stored == null) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        if (!Objects.equals(stored.getRoleCode(), roleUpdateForm.getRoleCode())
                && grants.actorRoleIds().contains(stored.getRoleId())) {
            throw new AccessDeniedException("system:role:update");
        }

        RoleEntity existRoleEntity = roleMapper.getByRoleName(roleUpdateForm.getRoleName());
        if (null != existRoleEntity && !existRoleEntity.getRoleId().equals(roleUpdateForm.getRoleId())) {
            return ApiResponse.userErrorParam("角色名称重复");
        }

        existRoleEntity = roleMapper.getByRoleCode(roleUpdateForm.getRoleCode());
        if (null != existRoleEntity && !existRoleEntity.getRoleId().equals(roleUpdateForm.getRoleId())) {
            return ApiResponse.userErrorParam("角色编码重复，重复的角色为：" + existRoleEntity.getRoleName());
        }

        RoleEntity roleEntity = BeanCopyUtils.copy(roleUpdateForm, RoleEntity.class);
        roleMapper.updateById(roleEntity);
        return ApiResponse.ok();
    }

    /**
     * 根据id获取角色数据
     */
    public ApiResponse<RoleVO> getRoleById(Long roleId) {
        RoleEntity roleEntity = roleMapper.selectById(roleId);
        if (null == roleEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        RoleVO role = BeanCopyUtils.copy(roleEntity, RoleVO.class);
        return ApiResponse.ok(role);
    }

    /**
     * 获取所有角色列表
     */
    public ApiResponse<List<RoleVO>> getAllRole() {
        List<RoleEntity> roleEntityList = roleMapper.selectList(null);
        List<RoleVO> roleList = BeanCopyUtils.copyList(roleEntityList, RoleVO.class);
        return ApiResponse.ok(roleList);
    }

    @Transactional(readOnly = true)
    public ApiResponse<List<AssignableRoleVO>> assignable() {
        var roles = roleMapper.selectList(Wrappers.<RoleEntity>lambdaQuery()
                .select(RoleEntity::getRoleId, RoleEntity::getRoleName)
                .orderByAsc(RoleEntity::getRoleId));
        var assignable = grants.assignableRoles();
        return ApiResponse.ok(roles.stream()
                .filter(role -> assignable.test(role.getRoleId()))
                .map(role -> new AssignableRoleVO(role.getRoleId(), role.getRoleName()))
                .toList());
    }
}
