package org.openats.modules.permission.role.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.modules.permission.role.dto.RoleCreateDTO;
import org.openats.modules.permission.role.dto.RoleUpdateDTO;
import org.openats.modules.permission.role.service.RoleService;
import org.openats.modules.permission.role.vo.AssignableRoleVO;
import org.openats.modules.permission.role.vo.RoleVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_ROLE)
public class RoleController {

    @Resource
    private RoleService roleService;

    @Operation(summary = "添加角色 ")
    @PostMapping("/role/add")
    @PreAuthorize("@permission.has('system:role:add')")
    public ApiResponse<String> addRole(@Valid @RequestBody RoleCreateDTO roleAddForm) {
        return roleService.addRole(roleAddForm);
    }

    @Operation(summary = "删除角色 ")
    @GetMapping("/role/delete/{roleId}")
    @PreAuthorize("@permission.has('system:role:delete')")
    public ApiResponse<String> deleteRole(@PathVariable Long roleId) {
        return roleService.deleteRole(roleId);
    }

    @Operation(summary = "更新角色 ")
    @PostMapping("/role/update")
    @PreAuthorize("@permission.has('system:role:update')")
    public ApiResponse<String> updateRole(@Valid @RequestBody RoleUpdateDTO roleUpdateDTO) {
        return roleService.updateRole(roleUpdateDTO);
    }

    @Operation(summary = "获取角色数据 ")
    @GetMapping("/role/get/{roleId}")
    @PreAuthorize("@permission.has('system:role:query')")
    public ApiResponse<RoleVO> getRole(@PathVariable("roleId") Long roleId) {
        return roleService.getRoleById(roleId);
    }

    @Operation(summary = "获取所有角色 ")
    @GetMapping("/role/getAll")
    @PreAuthorize("@permission.has('system:role:query')")
    public ApiResponse<List<RoleVO>> getAllRole() {
        return roleService.getAllRole();
    }

    @Operation(summary = "获取当前操作人可分配的角色选项")
    @GetMapping("/role/assignable")
    @PreAuthorize("@permission.has('system:role:employee:add')")
    public ApiResponse<List<AssignableRoleVO>> assignable() {
        return roleService.assignable();
    }

}
