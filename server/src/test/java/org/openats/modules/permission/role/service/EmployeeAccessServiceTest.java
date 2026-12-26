package org.openats.modules.permission.role.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.menu.vo.MenuVO;
import org.openats.modules.permission.role.adapter.EmployeeRoleAdapter;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.vo.RoleVO;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeAccessServiceTest {
    private final EmployeeDirectory employees = mock(EmployeeDirectory.class);
    private final RoleEmployeeService roles = mock(RoleEmployeeService.class);
    private final RoleMenuService menus = mock(RoleMenuService.class);
    private final EmployeeAccessService access = new EmployeeAccessService(employees, roles, menus);

    @Test void onlyAssignedPermissionsAreReturned() {
        var user = new EmployeeProfile();
        user.setDisabledFlag(false);
        user.setDeletedFlag(false);
        user.setAdministratorFlag(false);
        when(employees.findById(7L)).thenReturn(user);
        var role = new RoleVO();
        role.setRoleId(2L);
        role.setRoleCode("viewer");
        when(roles.getRoleIdList(7L)).thenReturn(List.of(role));
        var item = new MenuVO();
        item.setPermsType(1);
        item.setApiPerms("read,list,read");
        item.setMenuId(5L);
        when(menus.getMenuList(List.of(2L), false)).thenReturn(List.of(item));
        var grants = access.forEmployee(7L);
        assertEquals(Set.of("viewer"), grants.roleCodes());
        assertEquals(Set.of("read", "list"), grants.permissions());
        assertEquals(5L, grants.menus().get(0).getMenuId());
    }

    @Test void missingDisabledAndDeletedEmployeesCannotGetGrants() {
        assertTrue(access.forEmployee(7L).permissions().isEmpty());
        var user = new EmployeeProfile();
        user.setAdministratorFlag(true);
        when(employees.findById(7L)).thenReturn(user);
        for (boolean deleted : List.of(false, true)) {
            user.setDeletedFlag(deleted);
            user.setDisabledFlag(!deleted);
            var grants = access.forEmployee(7L);
            assertTrue(grants.menus().isEmpty() && grants.permissions().isEmpty() && grants.roleCodes().isEmpty());
        }
        verifyNoInteractions(roles, menus);
    }

    @Test void emptyReplacementClearsMembershipWithoutInserting() {
        var mapper = mock(RoleEmployeeMapper.class);
        var adapter = new EmployeeRoleAdapter(mapper, roles);
        adapter.replace(7L, List.of());
        verify(mapper).deleteByEmployeeId(7L);
        verifyNoInteractions(roles);
        assertTrue(adapter.findAssignments(List.of()).isEmpty());
        verifyNoMoreInteractions(mapper);
    }

    @Test void roleReplacementUsesTheTargetEmployee() {
        var mapper = mock(RoleEmployeeMapper.class);
        new EmployeeRoleAdapter(mapper, roles).replace(7L, List.of(2L, 3L));
        var order = inOrder(mapper, roles);
        order.verify(mapper).deleteByEmployeeId(7L);
        order.verify(roles).batchInsert(argThat(rows -> rows.size() == 2
                && rows.stream().allMatch(r -> r.getEmployeeId().equals(7L))
                && rows.get(0).getRoleId().equals(2L) && rows.get(1).getRoleId().equals(3L)));
    }
}
