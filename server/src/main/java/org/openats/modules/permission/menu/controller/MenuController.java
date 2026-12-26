package org.openats.modules.permission.menu.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.model.RequestContext;
import org.openats.common.model.RequestUrlVO;
import org.openats.common.response.ApiResponse;
import org.openats.modules.permission.menu.dto.MenuCreateDTO;
import org.openats.modules.permission.menu.dto.MenuUpdateDTO;
import org.openats.modules.permission.menu.service.MenuService;
import org.openats.modules.permission.menu.vo.MenuTreeVO;
import org.openats.modules.permission.menu.vo.MenuVO;
import org.springframework.web.bind.annotation.*;

/**
 * 菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_MENU)
public class MenuController {

    @Resource
    private MenuService menuService;

    @Operation(summary = "添加菜单 ")
    @PostMapping("/menu/add")
    @SaCheckPermission("system:menu:add")
    public ApiResponse<String> addMenu(@RequestBody @Valid MenuCreateDTO menuAddForm) {
        menuAddForm.setCreateUserId(RequestContext.getRequestUserId());
        return menuService.addMenu(menuAddForm);
    }

    @Operation(summary = "更新菜单 ")
    @PostMapping("/menu/update")
    @SaCheckPermission("system:menu:update")
    public ApiResponse<String> updateMenu(@RequestBody @Valid MenuUpdateDTO menuUpdateForm) {
        menuUpdateForm.setUpdateUserId(RequestContext.getRequestUserId());
        return menuService.updateMenu(menuUpdateForm);
    }

    @Operation(summary = "批量删除菜单 ")
    @GetMapping("/menu/batchDelete")
    @SaCheckPermission("system:menu:batchDelete")
    public ApiResponse<String> batchDeleteMenu(@RequestParam("menuIdList") List<Long> menuIdList) {
        return menuService.batchDeleteMenu(menuIdList, RequestContext.getRequestUserId());
    }

    @Operation(summary = "查询菜单列表 ")
    @GetMapping("/menu/query")
    public ApiResponse<List<MenuVO>> queryMenuList() {
        return ApiResponse.ok(menuService.queryMenuList(null));
    }

    @Operation(summary = "查询菜单详情 ")
    @GetMapping("/menu/detail/{menuId}")
    public ApiResponse<MenuVO> getMenuDetail(@PathVariable Long menuId) {
        return menuService.getMenuDetail(menuId);
    }

    @Operation(summary = "查询菜单树 ")
    @GetMapping("/menu/tree")
    public ApiResponse<List<MenuTreeVO>> queryMenuTree(@RequestParam("onlyMenu") Boolean onlyMenu) {
        return menuService.queryMenuTree(onlyMenu);
    }

    @Operation(summary = "获取所有请求路径 ")
    @GetMapping("/menu/auth/url")
    public ApiResponse<List<RequestUrlVO>> getAuthUrl() {
        return menuService.getAuthUrl();
    }
}
