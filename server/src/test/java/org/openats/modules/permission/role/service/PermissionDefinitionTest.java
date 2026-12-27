package org.openats.modules.permission.role.service;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.menu.dto.MenuUpdateDTO;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.menu.enums.MenuPermsTypeEnum;
import org.openats.modules.permission.menu.mapper.MenuMapper;
import org.openats.modules.permission.menu.service.MenuService;
import org.openats.modules.permission.role.dto.RoleUpdateDTO;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PermissionDefinitionTest {
    private final RoleService roles = new RoleService();
    private final MenuService menus = new MenuService();
    private final RoleMapper roleMapper = mock(RoleMapper.class);
    private final MenuMapper menuMapper = mock(MenuMapper.class);
    private final RoleGrantGuard grants = mock(RoleGrantGuard.class);
    private final RoleEntity role = new RoleEntity();
    private final MenuEntity menu = new MenuEntity();

    @BeforeEach
    void setUp() {
        when(grants.actorRoleIds()).thenReturn(Set.of(5L));
        when(grants.actorMenuIds()).thenReturn(Set.of(7L));
        when(menuMapper.isAssignedToRole(7L)).thenReturn(true);
        ReflectionTestUtils.setField(roles, "grants", grants);
        ReflectionTestUtils.setField(menus, "grants", grants);
        ReflectionTestUtils.setField(roles, "roleMapper", roleMapper);
        ReflectionTestUtils.setField(menus, "menuMapper", menuMapper);
        role.setRoleId(5L);
        role.setRoleCode("reader");
        when(roleMapper.selectById(5L)).thenReturn(role);
        menu.setMenuId(7L);
        menu.setPermsType(MenuPermsTypeEnum.SPRING_SECURITY.getValue());
        menu.setApiPerms("fixture:read");
        menu.setDeletedFlag(false);
        when(menuMapper.selectById(7L)).thenReturn(menu);
    }

    private RoleUpdateDTO roleUpdate(String code) {
        var form = new RoleUpdateDTO();
        form.setRoleId(5L);
        form.setRoleName("Updated label");
        form.setRoleCode(code);
        return form;
    }

    private MenuUpdateDTO menuUpdate(String actions) {
        var form = new MenuUpdateDTO();
        form.setMenuId(7L);
        form.setParentId(0L);
        form.setMenuName("Updated label");
        form.setApiPerms(actions);
        return form;
    }

    @Test void existingMenuModeStillLoadsDeclaredActions() {
        assertEquals(1, MenuPermsTypeEnum.SPRING_SECURITY.getValue());
        assertEquals(Set.of("fixture:read", "fixture:write"),
                MenuItem.declaredActions(1, "fixture:read,fixture:write"));
        assertTrue(MenuItem.declaredActions(null, "fixture:read").isEmpty());
    }

    @Test void cannotRenameOwnGrantedRoleCode() {
        assertThrows(AccessDeniedException.class, () -> roles.updateRole(roleUpdate("approver")));
        verify(roleMapper, never()).updateById(any(RoleEntity.class));
    }

    @Test void mayEditOwnRoleLabelWithUnchangedCode() {
        assertTrue(roles.updateRole(roleUpdate("reader")).getOk());
        verify(roleMapper).updateById(any(RoleEntity.class));
    }

    @Test void cannotAddAnActionToAnAssignedMenu() {
        assertThrows(AccessDeniedException.class, () -> menus.updateMenu(menuUpdate("fixture:read,fixture:write")));
        verify(menuMapper, never()).updateById(any(MenuEntity.class));
    }

    @Test void mayEditMenuLabelWithUnchangedActions() {
        assertTrue(menus.updateMenu(menuUpdate("fixture:read")).getOk());
        verify(menuMapper).updateById(any(MenuEntity.class));
    }

    @Test void reactivatingAStoredActionAlsoRequiresAuthorization() {
        menu.setPermsType(null);
        var form = menuUpdate(null);
        form.setPermsType(1);
        assertThrows(AccessDeniedException.class, () -> menus.updateMenu(form));
        verify(menuMapper, never()).updateById(any(MenuEntity.class));
    }

    @Test void mayDelegateAnOwnedActionToAnotherAssignedMenu() {
        when(grants.actorMenuIds()).thenReturn(Set.of(8L));
        assertTrue(menus.updateMenu(menuUpdate("fixture:read,fixture:write")).getOk());
        verify(grants).requireAction("system:role:menu:update");
        verify(grants).requireAction("fixture:write");
        verify(menuMapper).updateById(any(MenuEntity.class));
    }

    @Test void cannotDelegateAnUnownedActionToAnotherAssignedMenu() {
        when(grants.actorMenuIds()).thenReturn(Set.of(8L));
        doThrow(new AccessDeniedException("fixture:write")).when(grants).requireAction("fixture:write");
        assertThrows(AccessDeniedException.class, () -> menus.updateMenu(menuUpdate("fixture:read,fixture:write")));
        verify(menuMapper, never()).updateById(any(MenuEntity.class));
    }

    @Test void mayDefineActionsOnAnUnassignedMenu() {
        when(menuMapper.isAssignedToRole(7L)).thenReturn(false);
        assertTrue(menus.updateMenu(menuUpdate("fixture:new")).getOk());
        verify(menuMapper).updateById(any(MenuEntity.class));
        verify(grants, never()).requireAction(anyString());
    }
}
