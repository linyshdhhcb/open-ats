package org.openats.modules.permission.menu.service;

import cn.hutool.core.collection.CollectionUtil;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.math.NumberUtils;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.model.RequestUrlVO;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.TextUtils;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.menu.dto.MenuCreateDTO;
import org.openats.modules.permission.menu.dto.MenuDTO;
import org.openats.modules.permission.menu.dto.MenuUpdateDTO;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.menu.enums.MenuTypeEnum;
import org.openats.modules.permission.menu.mapper.MenuMapper;
import org.openats.modules.permission.menu.vo.MenuTreeVO;
import org.openats.modules.permission.menu.vo.MenuVO;
import org.openats.modules.permission.role.service.RoleGrantGuard;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

/**
 * 菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class MenuService {

    private static final Set<String> VIEWS = loadViews();

    private static Set<String> loadViews() {
        try {
            return new ClassPathResource("menu-views.txt").getContentAsString(StandardCharsets.UTF_8)
                    .lines().collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new IllegalStateException("缺少当前菜单组件清单", e);
        }
    }

    private static boolean missingView(MenuDTO menu, String stored) {
        if (!MenuTypeEnum.MENU.getValue().equals(menu.getMenuType()) || Boolean.TRUE.equals(menu.getFrameFlag())) {
            return false;
        }
        String view = menu.getComponent() == null ? stored : menu.getComponent();
        return view == null || !VIEWS.contains(view);
    }

    @Resource
    private MenuMapper menuMapper;

    @Resource
    private RoleGrantGuard grants;

    @Resource
    private List<RequestUrlVO> authUrl;

    /**
     * 添加菜单
     *
     */
    public synchronized ApiResponse<String> addMenu(MenuCreateDTO menuAddForm) {
        if (missingView(menuAddForm, null)) {
            return ApiResponse.userErrorParam("组件路径不存在");
        }
        // 校验菜单名称
        if (this.validateMenuName(menuAddForm)) {
            return ApiResponse.userErrorParam("菜单名称已存在");
        }
        // 校验前端权限字符串
        if (this.validateWebPerms(menuAddForm)) {
            return ApiResponse.userErrorParam("前端权限字符串已存在");
        }
        MenuEntity menuEntity = BeanCopyUtils.copy(menuAddForm, MenuEntity.class);
        menuMapper.insert(menuEntity);
        return ApiResponse.ok();
    }

    /**
     * 更新菜单
     *
     */
    @Transactional(rollbackFor = Exception.class)
    public synchronized ApiResponse<String> updateMenu(MenuUpdateDTO menuUpdateForm) {
        grants.lock();
        //校验菜单是否存在
        MenuEntity selectMenu = menuMapper.selectById(menuUpdateForm.getMenuId());
        if (selectMenu == null) {
            return ApiResponse.userErrorParam("菜单不存在");
        }
        if (selectMenu.getDeletedFlag()) {
            return ApiResponse.userErrorParam("菜单已被删除");
        }
        checkAddedActions(selectMenu, menuUpdateForm);
        if (missingView(menuUpdateForm, selectMenu.getComponent())) {
            return ApiResponse.userErrorParam("组件路径不存在");
        }
        //校验菜单名称
        if (this.validateMenuName(menuUpdateForm)) {
            return ApiResponse.userErrorParam("菜单名称已存在");
        }
        // 校验前端权限字符串
        if (this.validateWebPerms(menuUpdateForm)) {
            return ApiResponse.userErrorParam("前端权限字符串已存在");
        }
        if (menuUpdateForm.getMenuId().equals(menuUpdateForm.getParentId())) {
            return ApiResponse.userErrorParam("上级菜单不能为自己");
        }
        MenuEntity menuEntity = BeanCopyUtils.copy(menuUpdateForm, MenuEntity.class);
        menuMapper.updateById(menuEntity);
        return ApiResponse.ok();
    }

    private void checkAddedActions(MenuEntity stored, MenuUpdateDTO update) {
        // MyBatis-Plus skips null fields in updateById. Check the resulting grant.
        Integer type = update.getPermsType() == null ? stored.getPermsType() : update.getPermsType();
        String actions = Objects.toString(update.getApiPerms(), stored.getApiPerms());
        var added = new HashSet<>(MenuItem.declaredActions(type, actions));
        added.removeAll(MenuItem.declaredActions(stored.getPermsType(), stored.getApiPerms()));
        if (added.isEmpty() || !menuMapper.isAssignedToRole(stored.getMenuId())) return;
        grants.requireAction("system:menu:update");
        if (grants.actorMenuIds().contains(stored.getMenuId())) {
            throw new AccessDeniedException(RoleGrantGuard.UPDATE_MENUS);
        }
        grants.requireAction(RoleGrantGuard.UPDATE_MENUS);
        added.forEach(grants::requireAction);
    }

    /**
     * 批量删除菜单
     *
     */
    public synchronized ApiResponse<String> batchDeleteMenu(List<Long> menuIdList, Long employeeId) {
        if (CollectionUtils.isEmpty(menuIdList)) {
            return ApiResponse.userErrorParam("所选菜单不能为空");
        }
        menuMapper.deleteByMenuIdList(menuIdList, employeeId, Boolean.TRUE);
        //孩子节点也需要删除
        this.recursiveDeleteChildren(menuIdList, employeeId);
        return ApiResponse.ok();
    }

    private void recursiveDeleteChildren(List<Long> menuIdList, Long employeeId) {
        List<Long> childrenMenuIdList = menuMapper.selectMenuIdByParentIdList(menuIdList);
        if (CollectionUtil.isEmpty(childrenMenuIdList)) {
            return;
        }
        menuMapper.deleteByMenuIdList(childrenMenuIdList, employeeId, Boolean.TRUE);
        recursiveDeleteChildren(childrenMenuIdList, employeeId);
    }

    /**
     * 校验菜单名称
     *
     */
    public <T extends MenuDTO> Boolean validateMenuName(T menuDTO) {
        MenuEntity menu = menuMapper.getByMenuName(menuDTO.getMenuName(), menuDTO.getParentId(), Boolean.FALSE);
        if (menuDTO instanceof MenuCreateDTO) {
            return menu != null;
        }
        if (menuDTO instanceof MenuUpdateDTO) {
            Long menuId = ((MenuUpdateDTO) menuDTO).getMenuId();
            return menu != null && menu.getMenuId().longValue() != menuId.longValue();
        }
        return true;
    }

    /**
     * 校验前端权限字符串
     *
     * @return true 重复 false 未重复
     */
    public <T extends MenuDTO> Boolean validateWebPerms(T menuDTO) {
        if(TextUtils.isEmpty(menuDTO.getWebPerms())){
            return false;
        }

        MenuEntity menu = menuMapper.getByWebPerms(menuDTO.getWebPerms(), Boolean.FALSE);
        if (menuDTO instanceof MenuCreateDTO) {
            return menu != null;
        }
        if (menuDTO instanceof MenuUpdateDTO) {
            Long menuId = ((MenuUpdateDTO) menuDTO).getMenuId();
            return menu != null && menu.getMenuId().longValue() != menuId.longValue();
        }
        return true;
    }

    /**
     * 查询菜单列表
     *
     */
    public List<MenuVO> queryMenuList(Boolean disabledFlag) {
        List<MenuVO> menuVOList = menuMapper.queryMenuList(Boolean.FALSE, disabledFlag, null);
        //根据ParentId进行分组
        Map<Long, List<MenuVO>> parentMap = menuVOList.stream().collect(Collectors.groupingBy(MenuVO::getParentId, Collectors.toList()));
        return this.filterNoParentMenu(parentMap, NumberUtils.LONG_ZERO);
    }

    /**
     * 过滤没有上级菜单的菜单列表
     *
     */
    private List<MenuVO> filterNoParentMenu(Map<Long, List<MenuVO>> parentMap, Long parentId) {
        // 获取本级菜单树List
        List<MenuVO> res = parentMap.getOrDefault(parentId, Lists.newArrayList());
        List<MenuVO> childMenu = Lists.newArrayList();
        // 循环遍历下级菜单
        res.forEach(e -> {
            List<MenuVO> menuList = this.filterNoParentMenu(parentMap, e.getMenuId());
            childMenu.addAll(menuList);
        });
        res.addAll(childMenu);
        return res;
    }

    /**
     * 查询菜单树
     *
     * @param onlyMenu 不查询功能点
     */
    public ApiResponse<List<MenuTreeVO>> queryMenuTree(Boolean onlyMenu) {
        List<Integer> menuTypeList = Lists.newArrayList();
        if (onlyMenu) {
            menuTypeList = Lists.newArrayList(MenuTypeEnum.CATALOG.getValue(), MenuTypeEnum.MENU.getValue());
        }
        List<MenuVO> menuVOList = menuMapper.queryMenuList(Boolean.FALSE, null, menuTypeList);
        //根据ParentId进行分组
        Map<Long, List<MenuVO>> parentMap = menuVOList.stream().collect(Collectors.groupingBy(MenuVO::getParentId, Collectors.toList()));
        List<MenuTreeVO> menuTreeVOList = this.buildMenuTree(parentMap, NumberUtils.LONG_ZERO);
        return ApiResponse.ok(menuTreeVOList);
    }

    /**
     * 构建菜单树
     *
     */
    List<MenuTreeVO> buildMenuTree(Map<Long, List<MenuVO>> parentMap, Long parentId) {
        // 获取本级菜单树List
        List<MenuTreeVO> res = parentMap.getOrDefault(parentId, Lists.newArrayList()).stream()
                .map(e -> BeanCopyUtils.copy(e, MenuTreeVO.class)).collect(Collectors.toList());
        // 循环遍历下级菜单
        res.forEach(e -> {
            e.setChildren(this.buildMenuTree(parentMap, e.getMenuId()));
        });
        return res;
    }

    /**
     * 查询菜单详情
     *
     */
    public ApiResponse<MenuVO> getMenuDetail(Long menuId) {
        //校验菜单是否存在
        MenuEntity selectMenu = menuMapper.selectById(menuId);
        if (selectMenu == null) {
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "菜单不存在");
        }
        if (selectMenu.getDeletedFlag()) {
            return ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR, "菜单已被删除");
        }
        MenuVO menuVO = BeanCopyUtils.copy(selectMenu, MenuVO.class);
        return ApiResponse.ok(menuVO);
    }

    /**
     * 获取系统所有请求路径
     */
    public ApiResponse<List<RequestUrlVO>> getAuthUrl() {
        return ApiResponse.ok(authUrl);
    }

}
