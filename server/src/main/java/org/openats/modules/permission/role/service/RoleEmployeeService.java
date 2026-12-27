package org.openats.modules.permission.role.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.openats.common.constant.StringConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.role.dto.RoleEmployeeQueryDTO;
import org.openats.modules.permission.role.dto.RoleEmployeeUpdateDTO;
import org.openats.modules.permission.role.entity.RoleEmployeeEntity;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.repository.RoleEmployeeRepository;
import org.openats.modules.permission.role.vo.RoleMemberVO;
import org.openats.modules.permission.role.vo.RoleSelectedVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色-员工
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class RoleEmployeeService {

    @Resource
    private RoleEmployeeMapper roleEmployeeMapper;
    @Resource
    private RoleGrantGuard grantGuard;
    @Resource
    private RoleMapper roleMapper;
    @Resource
    private EmployeeDirectory directory;
    @Resource
    private RoleEmployeeRepository roleEmployeeRepository;

    /**
     * 通过角色id，分页获取成员员工列表
     *
     */
    public ApiResponse<PageResult<RoleMemberVO>> queryEmployee(RoleEmployeeQueryDTO roleEmployeeQueryForm) {
        Page<?> page = PageQueryUtils.convert2PageQuery(roleEmployeeQueryForm);
        List<RoleMemberVO> employeeList = roleEmployeeMapper.selectRoleEmployeeByName(page, roleEmployeeQueryForm);
        List<Long> departmentIdList = employeeList.stream().map(RoleMemberVO::getDepartmentId)
                .filter(Objects::nonNull).distinct().toList();
        if (!departmentIdList.isEmpty()) {
            Map<Long, String> departmentIdNameMap = directory.departmentNames(departmentIdList);
            employeeList.forEach(e -> {
                e.setDepartmentName(departmentIdNameMap.getOrDefault(e.getDepartmentId(), StringConstants.EMPTY));
            });
        }
        return ApiResponse.ok(PageQueryUtils.convert2PageResult(page, employeeList));
    }

    public List<RoleMemberVO> getAllEmployeeByRoleId(Long roleId) {
        return roleEmployeeMapper.selectEmployeeByRoleId(roleId);
    }

    public List<Long> selectedIds(Long roleId) {
        return roleEmployeeMapper.selectVisibleEmployeeIds(roleId);
    }

    /**
     * 移除员工角色
     *
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> removeRoleEmployee(Long employeeId, Long roleId) {
        if (null == employeeId || null == roleId) {
            return ApiResponse.userErrorParam();
        }
        grantGuard.lock();
        grantGuard.requireAction(RoleGrantGuard.REMOVE_MEMBER);
        roleEmployeeMapper.deleteByEmployeeIdRoleId(employeeId, roleId);
        return ApiResponse.ok();
    }

    /**
     * 批量删除角色的成员员工
     *
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> batchRemoveRoleEmployee(RoleEmployeeUpdateDTO roleEmployeeUpdateForm) {
        grantGuard.lock();
        grantGuard.requireAction("system:role:employee:batch:delete");
        roleEmployeeMapper.batchDeleteEmployeeRole(roleEmployeeUpdateForm.getRoleId(), roleEmployeeUpdateForm.getEmployeeIdList());
        return ApiResponse.ok();
    }

    /**
     * 批量添加角色的成员员工
     *
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> batchAddRoleEmployee(RoleEmployeeUpdateDTO roleEmployeeUpdateForm) {
        Long roleId = roleEmployeeUpdateForm.getRoleId();
        Set<Long> addEmployeeIdList = grantGuard.lockNewMembers(roleId, roleEmployeeUpdateForm.getEmployeeIdList());
        if (addEmployeeIdList.isEmpty()) return ApiResponse.ok();
        List<RoleEmployeeEntity> roleEmployeeList = addEmployeeIdList.stream()
                .map(employeeId -> new RoleEmployeeEntity(roleId, employeeId))
                .toList();
        roleEmployeeRepository.saveBatch(roleEmployeeList);
        return ApiResponse.ok();
    }

    /**
     * 通过员工id获取员工角色
     *
     */
    public List<RoleSelectedVO> getRoleInfoListByEmployeeId(Long employeeId) {
        List<Long> roleIds = roleEmployeeMapper.selectRoleIdByEmployeeId(employeeId);
        List<RoleEntity> roleList = roleMapper.selectList(null);
        List<RoleSelectedVO> result = BeanCopyUtils.copyList(roleList, RoleSelectedVO.class);
        result.stream().forEach(item -> item.setSelected(roleIds.contains(item.getRoleId())));
        return result;
    }

}
