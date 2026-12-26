package org.openats.modules.permission.role.service;

import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.menu.mapper.MenuMapper;
import org.openats.modules.permission.menu.vo.MenuSimpleTreeVO;
import org.openats.modules.permission.menu.vo.MenuVO;
import org.openats.modules.permission.role.dto.RoleMenuUpdateDTO;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.entity.RoleMenuEntity;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.role.repository.RoleMenuRepository;
import org.openats.modules.permission.role.vo.RoleMenuTreeVO;
import org.springframework.stereotype.Service;

/**
 * 角色-菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class RoleMenuService {

    @Resource
    private RoleMapper roleMapper;
    @Resource
    private RoleMenuMapper roleMenuMapper;
    @Resource
    private RoleMenuRepository roleMenuRepository;
    @Resource
    private MenuMapper menuMapper;

    /**
     * 更新角色权限
     *
     */
    public ApiResponse<String> updateRoleMenu(RoleMenuUpdateDTO roleMenuUpdateForm) {
        //查询角色是否存在
        Long roleId = roleMenuUpdateForm.getRoleId();
        RoleEntity roleEntity = roleMapper.selectById(roleId);
        if (null == roleEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        List<RoleMenuEntity> roleMenuEntityList = Lists.newArrayList();
        RoleMenuEntity roleMenuEntity;
        for (Long menuId : roleMenuUpdateForm.getMenuIdList()) {
            roleMenuEntity = new RoleMenuEntity();
            roleMenuEntity.setRoleId(roleId);
            roleMenuEntity.setMenuId(menuId);
            roleMenuEntityList.add(roleMenuEntity);
        }
        roleMenuRepository.updateRoleMenu(roleMenuUpdateForm.getRoleId(), roleMenuEntityList);
        return ApiResponse.ok();
    }

    /**
     * 根据角色id集合，查询其所有的菜单权限
     *
     */
    public List<MenuVO> getMenuList(List<Long> roleIdList, Boolean administratorFlag) {
        //管理员返回所有菜单
        if(administratorFlag){
            List<MenuEntity> menuEntityList = roleMenuMapper.selectMenuListByRoleIdList(Lists.newArrayList(), false);
            return BeanCopyUtils.copyList(menuEntityList, MenuVO.class);
        }
        //非管理员 无角色 返回空菜单
        if (CollectionUtils.isEmpty(roleIdList)) {
            return new ArrayList<>();
        }
        List<MenuEntity> menuEntityList = roleMenuMapper.selectMenuListByRoleIdList(roleIdList, false);
        return BeanCopyUtils.copyList(menuEntityList, MenuVO.class);
    }

    /**
     * 获取角色关联菜单权限
     *
     */
    public ApiResponse<RoleMenuTreeVO> getRoleSelectedMenu(Long roleId) {
        RoleMenuTreeVO res = new RoleMenuTreeVO();
        res.setRoleId(roleId);
        //查询角色ID选择的菜单权限
        List<Long> selectedMenuId = roleMenuMapper.queryMenuIdByRoleId(roleId);
        res.setSelectedMenuId(selectedMenuId);
        //查询菜单权限
        List<MenuVO> menuVOList = menuMapper.queryMenuList(Boolean.FALSE, Boolean.FALSE, null);
        Map<Long, List<MenuVO>> parentMap = menuVOList.stream().collect(Collectors.groupingBy(MenuVO::getParentId, Collectors.toList()));
        List<MenuSimpleTreeVO> menuTreeList = this.buildMenuTree(parentMap, NumberUtils.LONG_ZERO);
        res.setMenuTreeList(menuTreeList);
        return ApiResponse.ok(res);
    }

    /**
     * 构建菜单树
     *
     */
    private List<MenuSimpleTreeVO> buildMenuTree(Map<Long, List<MenuVO>> parentMap, Long parentId) {
        // 获取本级菜单树List
        List<MenuSimpleTreeVO> res = parentMap.getOrDefault(parentId, Lists.newArrayList()).stream()
                .map(e -> BeanCopyUtils.copy(e, MenuSimpleTreeVO.class)).collect(Collectors.toList());
        // 循环遍历下级菜单
        res.forEach(e -> {
            e.setChildren(this.buildMenuTree(parentMap, e.getMenuId()));
        });
        return res;
    }
}
