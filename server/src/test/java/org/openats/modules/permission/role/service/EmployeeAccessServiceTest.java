package org.openats.modules.permission.role.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess.Grants;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.role.adapter.EmployeeRoleAdapter;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.role.repository.RoleEmployeeRepository;
import org.openats.modules.permission.role.vo.MenuActionVO;
import org.openats.modules.permission.role.vo.RoleVO;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeAccessServiceTest {
    private final RoleEmployeeMapper roles = mock(RoleEmployeeMapper.class);
    private final RoleMenuMapper menus = mock(RoleMenuMapper.class);
    private final EmployeeAccessService access = new EmployeeAccessService(roles, menus);

    private static EmployeeProfile account(boolean admin) {
        var user = new EmployeeProfile();
        user.setEmployeeId(7L);
        user.setDisabledFlag(false);
        user.setDeletedFlag(false);
        user.setAdministratorFlag(admin);
        return user;
    }

    private static RoleVO role(long id, String code) {
        var role = new RoleVO();
        role.setRoleId(id);
        role.setRoleCode(code);
        return role;
    }

    private static MenuEntity menu(long id, Integer type, String actions) {
        var menu = new MenuEntity();
        menu.setMenuId(id);
        menu.setPermsType(type);
        menu.setApiPerms(actions);
        return menu;
    }

    @Test void bothModesGrantTheSameActionsAndOnlyReadOneProjectionEach() {
        var user = account(false);
        var ids = List.of(2L, 3L);
        when(roles.selectRoleByEmployeeId(7L)).thenReturn(List.of(role(2, "viewer"), role(3, null)));
        when(menus.selectActionsByRoleIdList(ids)).thenReturn(List.of(
                new MenuActionVO(1, "read,list,read"), new MenuActionVO(1, "read,fixture:*")));
        var parent = menu(9, null, "ignored");
        parent.setComponent("/fixture.vue");
        parent.setVisibleFlag(false);
        when(menus.selectMenuListByRoleIdList(ids, false)).thenReturn(
                List.of(parent, menu(5, 1, "read,list,read"), menu(6, 1, "read,fixture:*")));

        var light = access.authorities(user);
        assertEquals(new Grants(Set.of("viewer"), List.of(), Set.of("read", "list", "fixture:*")), light);
        verify(roles).selectRoleByEmployeeId(7L);
        verify(menus).selectActionsByRoleIdList(ids);
        verifyNoMoreInteractions(roles, menus);

        var full = access.withMenus(user);
        assertEquals(light.roleCodes(), full.roleCodes());
        assertEquals(light.permissions(), full.permissions());
        assertEquals(List.of(9L, 5L, 6L), full.menus().stream().map(MenuItem::getMenuId).toList());
        assertEquals("/fixture.vue", full.menus().get(0).getComponent());
        assertFalse(full.menus().get(0).getVisibleFlag());
        verify(roles, times(2)).selectRoleByEmployeeId(7L);
        verify(menus).selectMenuListByRoleIdList(ids, false);
        verifyNoMoreInteractions(roles, menus);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void administratorSeesAllMenusButOnlyAssignedRoles(boolean hasRole) {
        var admin = account(true);
        when(roles.selectRoleByEmployeeId(7L)).thenReturn(hasRole ? List.of(role(2, "viewer")) : List.of());
        when(menus.selectActionsByRoleIdList(List.of())).thenReturn(List.of(new MenuActionVO(1, "read")));
        when(menus.selectMenuListByRoleIdList(List.of(), false)).thenReturn(List.of(menu(5, 1, "read")));
        var light = access.authorities(admin);
        var full = access.withMenus(admin);
        assertEquals(hasRole ? Set.of("viewer") : Set.of(), light.roleCodes());
        assertEquals(light.roleCodes(), full.roleCodes());
        assertEquals(Set.of("read"), light.permissions());
        assertEquals(light.permissions(), full.permissions());
        assertTrue(light.menus().isEmpty());
        assertEquals(5L, full.menus().get(0).getMenuId());
        verify(roles, times(2)).selectRoleByEmployeeId(7L);
        verify(menus).selectActionsByRoleIdList(List.of());
        verify(menus).selectMenuListByRoleIdList(List.of(), false);
        verifyNoMoreInteractions(roles, menus);
    }

    @Test void administratorsDoNotBypassGrantLoadFailures() {
        var failure = new IllegalStateException("fixture");
        when(menus.selectActionsByRoleIdList(List.of())).thenThrow(failure);
        when(menus.selectMenuListByRoleIdList(List.of(), false)).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> access.authorities(account(true))));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> access.withMenus(account(true))));
    }

    @Test void unassignedEmployeesNeverUseTheUnrestrictedMenuQuery() {
        var user = account(false);
        when(roles.selectRoleByEmployeeId(7L)).thenReturn(List.of());
        assertNoGrants(user);
        verify(roles, times(2)).selectRoleByEmployeeId(7L);
        verifyNoInteractions(menus);
    }

    @Test void membershipIsNotReusedAfterRemoval() {
        var user = account(false);
        when(roles.selectRoleByEmployeeId(7L)).thenReturn(List.of(role(2, "viewer"))).thenReturn(List.of());
        assertEquals(new Grants(Set.of("viewer"), List.of(), Set.of()), access.authorities(user));
        assertNoGrants(user);
        verify(roles, times(3)).selectRoleByEmployeeId(7L);
        verify(menus).selectActionsByRoleIdList(List.of(2L));
        verifyNoMoreInteractions(roles, menus);
    }

    @Test void invalidAccountsNeverLoadRolesOrMenus() {
        assertNoGrants(null);
        var user = account(true);
        for (Long id : new Long[]{null, 0L, -1L}) {
            user.setEmployeeId(id);
            assertNoGrants(user);
        }
        user.setEmployeeId(7L);
        for (Boolean invalid : new Boolean[]{true, null}) {
            user.setDisabledFlag(invalid);
            assertNoGrants(user);
            user.setDisabledFlag(false);
            user.setDeletedFlag(invalid);
            assertNoGrants(user);
            user.setDeletedFlag(false);
        }
        verifyNoInteractions(roles, menus);
    }

    private void assertNoGrants(EmployeeProfile user) {
        var none = new Grants(Set.of(), List.of(), Set.of());
        assertEquals(none, access.authorities(user));
        assertEquals(none, access.withMenus(user));
    }

    @Test void emptyReplacementClearsMembershipWithoutInserting() {
        var mapper = mock(RoleEmployeeMapper.class);
        var writes = mock(RoleEmployeeRepository.class);
        var guard = mock(RoleGrantGuard.class);
        when(mapper.selectRoleIdByEmployeeId(7L)).thenReturn(List.of(3L));
        var adapter = new EmployeeRoleAdapter(mapper, writes, guard);
        adapter.replace(7L, List.of());
        verify(guard).requireAction(RoleGrantGuard.REMOVE_MEMBER);
        verify(mapper).deleteByEmployeeIdRoleId(7L, 3L);
        verifyNoInteractions(writes);
        assertTrue(adapter.findAssignments(List.of()).isEmpty());
        verify(mapper).selectRoleIdByEmployeeId(7L);
        verifyNoMoreInteractions(mapper);
    }

    @Test void roleReplacementUsesTheTargetEmployee() {
        var mapper = mock(RoleEmployeeMapper.class);
        var writes = mock(RoleEmployeeRepository.class);
        var guard = mock(RoleGrantGuard.class);
        when(mapper.selectRoleIdByEmployeeId(7L)).thenReturn(List.of(11L));
        new EmployeeRoleAdapter(mapper, writes, guard).replace(7L, List.of(2L, 3L));
        var order = inOrder(guard, mapper, writes);
        order.verify(guard).requireAddMembers(List.of(7L), Set.of(2L, 3L));
        order.verify(guard).requireAction(RoleGrantGuard.REMOVE_MEMBER);
        order.verify(mapper).deleteByEmployeeIdRoleId(7L, 11L);
        order.verify(writes).saveBatch(argThat(rows -> rows.size() == 2
                && rows.stream().allMatch(r -> r.getEmployeeId().equals(7L))
                && rows.stream().map(r -> r.getRoleId()).toList().equals(List.of(2L, 3L))));
    }
}
