package org.openats.modules.permission.role.service;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.role.adapter.EmployeeRoleAdapter;
import org.openats.modules.permission.role.dto.RoleDataScopeUpdateDTO;
import org.openats.modules.permission.role.dto.RoleEmployeeUpdateDTO;
import org.openats.modules.permission.role.dto.RoleMenuUpdateDTO;
import org.openats.modules.permission.role.entity.RoleDataScopeEntity;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.mapper.RoleDataScopeMapper;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.role.repository.RoleDataScopeRepository;
import org.openats.modules.permission.role.repository.RoleEmployeeRepository;
import org.openats.modules.permission.role.repository.RoleMenuRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoleGrantTest {
    private final RoleEmployeeMapper memberships = mock(RoleEmployeeMapper.class);
    private final RoleMenuMapper menus = mock(RoleMenuMapper.class);
    private final RoleDataScopeMapper scopes = mock(RoleDataScopeMapper.class);
    private final RoleMapper roles = mock(RoleMapper.class);
    private final EmployeeDirectory directory = mock(EmployeeDirectory.class);
    private final RoleGrantGuard guard = new RoleGrantGuard(memberships, menus, scopes, roles, new PermissionChecker(), directory);
    private final RoleEmployeeRepository writes = mock(RoleEmployeeRepository.class);
    private final EmployeeRoleAdapter employeeRoles = new EmployeeRoleAdapter(memberships, writes, guard);
    private final RoleEmployeeService service = new RoleEmployeeService();

    @BeforeEach void setup() {
        StaffTestIdentity.login(7L, false, null);
        ReflectionTestUtils.setField(service, "roleEmployeeMapper", memberships);
        ReflectionTestUtils.setField(service, "roleEmployeeRepository", writes);
        ReflectionTestUtils.setField(service, "grantGuard", guard);
        when(memberships.selectRoleIdByEmployeeId(7L)).thenReturn(List.of(2L));
        when(roles.selectById(anyLong())).thenReturn(new RoleEntity());
        when(directory.lockActiveEmployeeIds(anyCollection())).thenAnswer(call ->
                Set.copyOf(call.<java.util.Collection<Long>>getArgument(0)));
    }

    @AfterEach void clear() { StaffTestIdentity.clear(); }

    private void grantActions(String actions) {
        var menu = new MenuEntity();
        menu.setMenuId(12L);
        menu.setPermsType(1);
        menu.setApiPerms(actions);
        when(menus.selectMenuListByRoleIdList(List.of(2L), false)).thenReturn(List.of(menu));
    }

    private static RoleEmployeeUpdateDTO batch(Long... ids) {
        var form = new RoleEmployeeUpdateDTO();
        form.setRoleId(4L);
        form.setEmployeeIdList(Set.of(ids));
        return form;
    }

    @Test void clearedSecurityContextIsDeniedBeforeRoleLock() {
        StaffTestIdentity.login(7L, true, null);
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, () -> service.batchAddRoleEmployee(batch(8L)));
        verify(memberships, never()).lockGrantChanges();
        verifyNoInteractions(writes);
    }

    @Test void assignmentRechecksGrantsEvenIfSnapshotStillAllowsTheAction() {
        StaffTestIdentity.login(7L, false, null, RoleGrantGuard.ADD_MEMBER);
        grantActions("system:role:employee:delete");
        assertThrows(AccessDeniedException.class, () -> service.batchAddRoleEmployee(batch(8L)));
        verifyNoInteractions(writes);
    }

    @Test void administratorCannotAddSelfInMixedBatch() {
        StaffTestIdentity.login(7L, true, null);
        assertThrows(AccessDeniedException.class, () -> service.batchAddRoleEmployee(batch(7L, 8L)));
        verifyNoInteractions(writes);
    }

    @Test void employeeEditMayKeepOwnRolesWithoutGrantPermission() {
        grantActions("system:employee:update");
        employeeRoles.replace(7L, List.of(2L));
        verifyNoInteractions(writes);
        verify(memberships, never()).deleteByEmployeeIdRoleId(any(), any());
    }

    @Test void editingOwnMembershipCannotAddEvenForAdministrator() {
        StaffTestIdentity.login(7L, true, null);
        assertThrows(AccessDeniedException.class, () -> employeeRoles.replace(7L, List.of(4L)));
        verifyNoInteractions(writes);
        verify(memberships, never()).deleteByEmployeeIdRoleId(any(), any());
    }

    @Test void employeeMaintenanceAloneCannotAssignRolesOnCreateOrEdit() {
        grantActions("system:employee:add,system:employee:update");
        assertThrows(AccessDeniedException.class, () -> employeeRoles.assign(8L, List.of(4L)));
        assertThrows(AccessDeniedException.class, () -> employeeRoles.replace(8L, List.of(4L)));
        verifyNoInteractions(writes);
    }

    @Test void editingWithoutRoleVisibilityCanOnlyPreserveAssignments() {
        grantActions("system:employee:update,system:role:employee:*");
        when(memberships.selectRoleIdByEmployeeId(8L)).thenReturn(List.of(4L));
        employeeRoles.replace(8L, null);
        employeeRoles.replace(8L, List.of(4L));
        assertThrows(AccessDeniedException.class, () -> employeeRoles.replace(8L, List.of()));
        assertThrows(AccessDeniedException.class, () -> employeeRoles.replace(8L, List.of(4L, 5L)));
        verify(memberships, never()).deleteByEmployeeIdRoleId(any(), any());
        verifyNoInteractions(writes);
    }

    @Test void grantedEditorMayAssignWithinAuthority() {
        grantActions("system:employee:update,system:employee:role:query,system:role:employee:*");
        when(menus.queryMenuIdByRoleId(4L)).thenReturn(List.of(12L));
        employeeRoles.replace(8L, List.of(4L));
        verify(writes).saveBatch(argThat(rows -> rows.size() == 1
                && rows.stream().allMatch(row -> row.getEmployeeId().equals(8L) && row.getRoleId().equals(4L))));
    }

    @Test void delegatedRoleCannotExceedActorMenuOrScope() {
        grantActions(RoleGrantGuard.ADD_MEMBER);
        when(menus.queryMenuIdByRoleId(4L)).thenReturn(List.of(15L));
        assertThrows(AccessDeniedException.class, () -> service.batchAddRoleEmployee(batch(8L)));
        when(menus.queryMenuIdByRoleId(4L)).thenReturn(List.of(12L));
        var scope = new RoleDataScopeEntity();
        scope.setDataScopeType(1);
        scope.setViewType(10);
        when(scopes.listByRoleId(4L)).thenReturn(List.of(scope));
        assertThrows(AccessDeniedException.class, () -> service.batchAddRoleEmployee(batch(8L)));
        verifyNoInteractions(writes);
    }

    @Test void removalNeedsCorrespondingPermissionBeforeAnyMembershipWrite() {
        grantActions("system:employee:update,system:employee:role:query,system:role:employee:batch:delete");
        when(memberships.selectRoleIdByEmployeeId(8L)).thenReturn(List.of(4L));
        assertThrows(AccessDeniedException.class, () -> employeeRoles.replace(8L, List.of()));
        assertThrows(AccessDeniedException.class, () -> service.removeRoleEmployee(8L, 4L));
        verify(memberships, never()).deleteByEmployeeIdRoleId(any(), any());
        assertTrue(service.batchRemoveRoleEmployee(batch(8L)).getOk());
        verify(memberships).batchDeleteEmployeeRole(4L, Set.of(8L));
    }

    @Test void mixedMenuEditsCheckSelfAndDelegationBeforeReplacement() {
        var service = new RoleMenuService();
        var changes = mock(RoleMenuRepository.class);
        ReflectionTestUtils.setField(service, "roleMapper", roles);
        ReflectionTestUtils.setField(service, "roleMenuRepository", changes);
        ReflectionTestUtils.setField(service, "grantGuard", guard);
        var form = new RoleMenuUpdateDTO();
        form.setRoleId(2L);
        form.setMenuIdList(List.of(12L, 88L));
        StaffTestIdentity.login(7L, true, null);
        assertThrows(AccessDeniedException.class, () -> service.updateRoleMenu(form));
        StaffTestIdentity.login(7L, false, null);
        grantActions(RoleGrantGuard.UPDATE_MENUS);
        form.setRoleId(4L);
        assertThrows(AccessDeniedException.class, () -> service.updateRoleMenu(form));
        verifyNoInteractions(changes);
        form.setMenuIdList(List.of(12L));
        assertTrue(service.updateRoleMenu(form).getOk());
        verify(changes).updateRoleMenu(eq(4L), anyList());
    }

    @Test void dataScopeChangesCheckSelfAndDelegationBeforeWrite() {
        var service = new RoleDataScopeService();
        var changes = mock(RoleDataScopeRepository.class);
        when(changes.getBaseMapper()).thenReturn(scopes);
        ReflectionTestUtils.setField(service, "grantGuard", guard);
        ReflectionTestUtils.setField(service, "roleDataScopeRepository", changes);
        var item = new RoleDataScopeUpdateDTO.RoleUpdateDataScopeListFormItem();
        item.setDataScopeType(1);
        item.setViewType(10);
        var form = new RoleDataScopeUpdateDTO();
        form.setRoleId(2L);
        form.setDataScopeItemList(List.of(item));
        StaffTestIdentity.login(7L, true, null);
        assertThrows(AccessDeniedException.class, () -> service.updateRoleDataScopeList(form));
        form.setRoleId(4L);
        StaffTestIdentity.login(7L, false, null);
        grantActions(RoleGrantGuard.UPDATE_SCOPE);
        assertThrows(AccessDeniedException.class, () -> service.updateRoleDataScopeList(form));
        verify(scopes, never()).deleteByRoleId(any());
        verify(changes, never()).saveBatch(anyCollection());
        StaffTestIdentity.login(7L, true, null);
        assertTrue(service.updateRoleDataScopeList(form).getOk());
        verify(changes).saveBatch(anyCollection());
    }
}
