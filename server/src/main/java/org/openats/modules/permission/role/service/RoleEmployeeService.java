package org.openats.modules.permission.role.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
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
import org.openats.modules.permission.role.vo.RoleVO;
import org.springframework.stereotype.Service;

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
    private RoleMapper roleMapper;
    @Resource
    private EmployeeDirectory directory;
    @Resource
    private RoleEmployeeRepository roleEmployeeRepository;

    /**
     * 批量插入
     *
     */
    public void batchInsert(List<RoleEmployeeEntity> roleEmployeeList) {
        roleEmployeeRepository.saveBatch(roleEmployeeList);
    }

    /**
     * 通过角色id，分页获取成员员工列表
     *
     */
    public ApiResponse<PageResult<RoleMemberVO>> queryEmployee(RoleEmployeeQueryDTO roleEmployeeQueryForm) {
        Page page = PageQueryUtils.convert2PageQuery(roleEmployeeQueryForm);
        List<RoleMemberVO> employeeList = roleEmployeeMapper.selectRoleEmployeeByName(page, roleEmployeeQueryForm)
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        List<Long> departmentIdList = employeeList.stream().filter(e -> e != null && e.getDepartmentId() != null).map(RoleMemberVO::getDepartmentId).collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(departmentIdList)) {
            Map<Long, String> departmentIdNameMap = directory.departmentNames(departmentIdList);
            employeeList.forEach(e -> {
                e.setDepartmentName(departmentIdNameMap.getOrDefault(e.getDepartmentId(), StringConstants.EMPTY));
            });
        }
        PageResult<RoleMemberVO> pageResult = PageQueryUtils.convert2PageResult(page, employeeList, RoleMemberVO.class);
        return ApiResponse.ok(pageResult);
    }

    public List<RoleMemberVO> getAllEmployeeByRoleId(Long roleId) {
        return roleEmployeeMapper.selectEmployeeByRoleId(roleId);
    }

    /**
     * 移除员工角色
     *
     */
    public ApiResponse<String> removeRoleEmployee(Long employeeId, Long roleId) {
        if (null == employeeId || null == roleId) {
            return ApiResponse.userErrorParam();
        }
        roleEmployeeMapper.deleteByEmployeeIdRoleId(employeeId, roleId);
        return ApiResponse.ok();
    }

    /**
     * 批量删除角色的成员员工
     *
     */
    public ApiResponse<String> batchRemoveRoleEmployee(RoleEmployeeUpdateDTO roleEmployeeUpdateForm) {
        roleEmployeeMapper.batchDeleteEmployeeRole(roleEmployeeUpdateForm.getRoleId(), roleEmployeeUpdateForm.getEmployeeIdList());
        return ApiResponse.ok();
    }

    /**
     * 批量添加角色的成员员工
     *
     */
    public ApiResponse<String> batchAddRoleEmployee(RoleEmployeeUpdateDTO roleEmployeeUpdateForm) {
        Long roleId = roleEmployeeUpdateForm.getRoleId();

        // 已选择的员工id列表
        Set<Long> selectedEmployeeIdList = roleEmployeeUpdateForm.getEmployeeIdList();
        // 数据库里已有的员工id列表
        Set<Long> dbEmployeeIdList = roleEmployeeMapper.selectEmployeeIdByRoleIdList(Lists.newArrayList(roleId));
        // 从已选择的员工id列表里 过滤数据库里不存在的 即需要添加的员工 id
        Set<Long> addEmployeeIdList = selectedEmployeeIdList.stream().filter(id -> !dbEmployeeIdList.contains(id)).collect(Collectors.toSet());

        // 添加角色员工
        if (CollectionUtils.isNotEmpty(addEmployeeIdList)) {
            List<RoleEmployeeEntity> roleEmployeeList = addEmployeeIdList.stream()
                    .map(employeeId -> new RoleEmployeeEntity(roleId, employeeId))
                    .collect(Collectors.toList());
            roleEmployeeRepository.saveBatch(roleEmployeeList);
        }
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

    /**
     * 根据员工id 查询角色id集合
     *
     */
    public List<RoleVO> getRoleIdList(Long employeeId) {
        return roleEmployeeMapper.selectRoleByEmployeeId(employeeId);
    }

}
