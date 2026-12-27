package org.openats.modules.permission.role.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.permission.role.dto.RoleEmployeeQueryDTO;
import org.openats.modules.permission.role.dto.RoleEmployeeUpdateDTO;
import org.openats.modules.permission.role.service.RoleEmployeeService;
import org.openats.modules.permission.role.vo.RoleMemberVO;
import org.openats.modules.permission.role.vo.RoleSelectedVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色的员工
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_ROLE_EMPLOYEE)
public class RoleEmployeeController {

    @Resource
    private RoleEmployeeService roleEmployeeService;

    @Operation(summary = "查询某个角色下的员工列表  ")
    @PostMapping("/role/employee/queryEmployee")
    public ApiResponse<PageResult<RoleMemberVO>> queryEmployee(@Valid @RequestBody RoleEmployeeQueryDTO roleEmployeeQueryForm) {
        return roleEmployeeService.queryEmployee(roleEmployeeQueryForm);
    }

    @Operation(summary = "获取某个角色下的所有员工列表(无分页)  ")
    @GetMapping("/role/employee/getAllEmployeeByRoleId/{roleId}")
    public ApiResponse<List<RoleMemberVO>> listAllEmployeeRoleId(@PathVariable Long roleId) {
        return ApiResponse.ok(roleEmployeeService.getAllEmployeeByRoleId(roleId));
    }

    @Operation(summary = "从角色成员列表中移除员工 ")
    @GetMapping("/role/employee/removeEmployee")
    @PreAuthorize("@permission.has('system:role:employee:delete')")
    public ApiResponse<String> removeEmployee(Long employeeId, Long roleId) {
        return roleEmployeeService.removeRoleEmployee(employeeId, roleId);
    }

    @Operation(summary = "从角色成员列表中批量移除员工 ")
    @PostMapping("/role/employee/batchRemoveRoleEmployee")
    @PreAuthorize("@permission.has('system:role:employee:batch:delete')")
    public ApiResponse<String> batchRemoveEmployee(@Valid @RequestBody RoleEmployeeUpdateDTO updateForm) {
        return roleEmployeeService.batchRemoveRoleEmployee(updateForm);
    }

    @Operation(summary = "角色成员列表中批量添加员工 ")
    @PostMapping("/role/employee/batchAddRoleEmployee")
    @PreAuthorize("@permission.has('system:role:employee:add')")
    public ApiResponse<String> addEmployeeList(@Valid @RequestBody RoleEmployeeUpdateDTO addForm) {
        return roleEmployeeService.batchAddRoleEmployee(addForm);
    }

    @Operation(summary = "获取员工所有选中的角色和所有角色 ")
    @GetMapping("/role/employee/getRoles/{employeeId}")
    public ApiResponse<List<RoleSelectedVO>> getRoleByEmployeeId(@PathVariable Long employeeId) {
        return ApiResponse.ok(roleEmployeeService.getRoleInfoListByEmployeeId(employeeId));
    }
}
