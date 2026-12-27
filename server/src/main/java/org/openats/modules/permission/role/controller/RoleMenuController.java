package org.openats.modules.permission.role.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.modules.permission.role.dto.RoleMenuUpdateDTO;
import org.openats.modules.permission.role.service.RoleMenuService;
import org.openats.modules.permission.role.vo.RoleMenuTreeVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色的菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_ROLE_MENU)
public class RoleMenuController {

    @Resource
    private RoleMenuService roleMenuService;

    @Operation(summary = "更新角色权限 ")
    @PostMapping("/role/menu/updateRoleMenu")
    @PreAuthorize("@permission.has('system:role:menu:update')")
    public ApiResponse<String> updateRoleMenu(@Valid @RequestBody RoleMenuUpdateDTO updateDTO) {
        return roleMenuService.updateRoleMenu(updateDTO);
    }

    @Operation(summary = "获取角色关联菜单权限 ")
    @GetMapping("/role/menu/getRoleSelectedMenu/{roleId}")
    @PreAuthorize("@permission.has('system:role:menu:query')")
    public ApiResponse<RoleMenuTreeVO> getRoleSelectedMenu(@PathVariable Long roleId) {
        return roleMenuService.getRoleSelectedMenu(roleId);
    }
}
