package org.openats.modules.permission.role.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.modules.permission.role.dto.RoleDataScopeUpdateDTO;
import org.openats.modules.permission.role.service.RoleDataScopeService;
import org.openats.modules.permission.role.vo.RoleDataScopeVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色的数据权限配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_ROLE_DATA_SCOPE)
public class RoleDataScopeController {

    @Resource
    private RoleDataScopeService roleDataScopeService;

    @Operation(summary = "获取某角色所设置的数据范围 ")
    @GetMapping("/role/dataScope/getRoleDataScopeList/{roleId}")
    @PreAuthorize("@permission.has('system:role:dataScope:query')")
    public ApiResponse<List<RoleDataScopeVO>> dataScopeListByRole(@PathVariable Long roleId) {
        return roleDataScopeService.getRoleDataScopeList(roleId);
    }

    @Operation(summary = "批量设置某角色数据范围 ")
    @PostMapping("/role/dataScope/updateRoleDataScopeList")
    @PreAuthorize("@permission.has('system:role:dataScope:update')")
    public ApiResponse<String> updateRoleDataScopeList(@RequestBody @Valid RoleDataScopeUpdateDTO roleDataScopeUpdateForm) {
        return roleDataScopeService.updateRoleDataScopeList(roleDataScopeUpdateForm);
    }

}
