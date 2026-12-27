package org.openats.modules.organization;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openats.common.validation.ValidateList;
import org.openats.infrastructure.security.authorization.StaffIdentityLoader;
import org.openats.infrastructure.security.config.StaffSecurityConfiguration;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.file.api.AvatarFiles;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.organization.api.EmployeeRoles;
import org.openats.modules.organization.department.cache.DepartmentCache;
import org.openats.modules.organization.department.controller.DepartmentController;
import org.openats.modules.organization.department.dto.DepartmentCreateDTO;
import org.openats.modules.organization.department.dto.DepartmentUpdateDTO;
import org.openats.modules.organization.department.entity.DepartmentEntity;
import org.openats.modules.organization.department.mapper.DepartmentMapper;
import org.openats.modules.organization.department.service.DepartmentService;
import org.openats.modules.organization.employee.controller.EmployeeController;
import org.openats.modules.organization.employee.dto.EmployeeDepartmentBatchUpdateDTO;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.openats.modules.organization.employee.repository.EmployeeRepository;
import org.openats.modules.organization.employee.service.EmployeeService;
import org.openats.modules.organization.position.controller.PositionController;
import org.openats.modules.organization.position.dto.PositionCreateDTO;
import org.openats.modules.organization.position.dto.PositionUpdateDTO;
import org.openats.modules.organization.position.entity.PositionEntity;
import org.openats.modules.organization.position.mapper.PositionMapper;
import org.openats.modules.organization.position.service.PositionService;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Exercise real method security and services. Only storage and unrelated collaborators are replaced. */
@SpringJUnitWebConfig(OrganizationWriteTest.Setup.class)
@MockitoBean(types = {StaffSessions.class, StaffIdentityLoader.class, SecurityPolicy.class,
        EmployeePasswords.class, EmployeeRoles.class, AvatarFiles.class})
class OrganizationWriteTest {
    @EnableWebMvc
    @Import({StaffSecurityConfiguration.class, DepartmentController.class, DepartmentService.class,
            EmployeeController.class, EmployeeService.class, PositionController.class, PositionService.class})
    static class Setup {}

    @MockitoBean(name = "staffPublicRequests") RequestMatcher publicRequests;
    @MockitoBean DepartmentMapper departments;
    @MockitoBean DepartmentCache cache;
    @MockitoBean EmployeeMapper employees;
    @MockitoBean EmployeeRepository changes;
    @MockitoBean PositionMapper positions;
    @Autowired DepartmentController department;
    @Autowired EmployeeController employee;
    @Autowired PositionController position;

    @AfterEach void clear() {
        StaffTestIdentity.clear();
        verifyNoMoreInteractions(departments, cache, employees, changes, positions);
    }

    private void denied(Runnable operation, String... actions) {
        StaffTestIdentity.login(7, false, null, actions);
        assertThrows(AccessDeniedException.class, operation::run);
        verifyNoInteractions(departments, cache, employees, changes, positions);
    }

    @Test void departmentCreationUsesRequestedParent() {
        var form = new DepartmentCreateDTO();
        form.setDepartmentName("Team");
        form.setParentId(2L);
        form.setSort(3);
        denied(() -> department.addDepartment(form), "system:department:update");
        StaffTestIdentity.login(7, false, null, "system:department:add");
        assertTrue(department.addDepartment(form).getOk());
        verify(departments).insert(argThat((DepartmentEntity row) -> row.getDepartmentId() == null
                && row.getParentId() == 2L && "Team".equals(row.getDepartmentName())));
        verify(cache).clearCache();
    }

    @Test void departmentUpdateRequiresParentAndExistingTarget() {
        var form = new DepartmentUpdateDTO();
        form.setDepartmentId(8L);
        form.setParentId(2L);
        form.setDepartmentName("Renamed");
        form.setSort(5);
        denied(() -> department.updateDepartment(form), "system:department:add");
        StaffTestIdentity.login(7, false, null, "system:department:update");
        form.setParentId(null);
        assertFalse(department.updateDepartment(form).getOk());
        verifyNoInteractions(departments, cache);
        form.setParentId(2L);
        assertFalse(department.updateDepartment(form).getOk());
        verify(departments).selectById(8L);
        verifyNoMoreInteractions(departments, cache);

        when(departments.selectById(8L)).thenReturn(new DepartmentEntity());
        assertTrue(department.updateDepartment(form).getOk());
        verify(departments, times(2)).selectById(8L);
        verify(departments).updateById(argThat((DepartmentEntity row) -> row.getDepartmentId() == 8L
                && row.getParentId() == 2L && row.getSort() == 5));
        verify(cache).clearCache();
    }

    @Test void departmentDeletionRequiresEmptyTarget() {
        denied(() -> department.deleteDepartment(8L), "system:department:update");
        StaffTestIdentity.login(7, false, null, "system:department:delete");
        when(departments.selectById(8L)).thenReturn(null, new DepartmentEntity());
        when(departments.countSubDepartment(8L)).thenReturn(1, 0);
        when(employees.countByDepartmentId(8L, false)).thenReturn(1, 0);
        assertFalse(department.deleteDepartment(8L).getOk()); // missing
        assertFalse(department.deleteDepartment(8L).getOk()); // child present
        assertFalse(department.deleteDepartment(8L).getOk()); // staff present
        verifyNoInteractions(cache);
        verify(departments, never()).deleteById(8L);

        assertTrue(department.deleteDepartment(8L).getOk());
        verify(departments, times(4)).selectById(8L);
        verify(departments, times(3)).countSubDepartment(8L);
        verify(employees, times(2)).countByDepartmentId(8L, false);
        verify(departments).deleteById(8L);
        verify(cache).clearCache();
    }

    @Test void employeeTransferRequiresCompleteBatch() {
        var ids = List.of(8L, 11L);
        var form = new EmployeeDepartmentBatchUpdateDTO();
        form.setEmployeeIdList(ids);
        form.setDepartmentId(3L);
        denied(() -> employee.batchUpdateDepartment(form), "system:employee:update");
        StaffTestIdentity.login(7, false, null, "system:employee:department:update");
        var first = new EmployeeEntity();
        first.setEmployeeId(8L);
        var second = new EmployeeEntity();
        second.setEmployeeId(11L);
        when(employees.selectBatchIds(ids)).thenReturn(List.of(first)).thenReturn(List.of(second, first));
        assertFalse(employee.batchUpdateDepartment(form).getOk());
        verifyNoInteractions(changes);
        assertTrue(employee.batchUpdateDepartment(form).getOk());
        verify(employees, times(2)).selectBatchIds(ids);
        verify(changes).updateBatchById(argThat(rows -> rows.stream().allMatch(row -> row.getDepartmentId() == 3L)
                && rows.stream().map(EmployeeEntity::getEmployeeId).toList().equals(ids)));
    }

    @Test void positionCreationUsesSubmittedFields() {
        var form = new PositionCreateDTO();
        form.setPositionName("Fixture");
        form.setSort(2);
        denied(() -> position.add(form), "*");
        StaffTestIdentity.login(9, true, null);
        assertTrue(position.add(form).getOk());
        verify(positions).insert(argThat((PositionEntity row) -> row.getPositionId() == null
                && "Fixture".equals(row.getPositionName()) && row.getSort() == 2));
    }

    @Test void positionUpdateUsesRequestedId() {
        var form = new PositionUpdateDTO();
        form.setPositionId(11L);
        form.setPositionName("New label");
        form.setSort(3);
        denied(() -> position.update(form), "*");
        StaffTestIdentity.login(9, true, null);
        assertTrue(position.update(form).getOk());
        verify(positions).updateById(argThat((PositionEntity row) -> row.getPositionId() == 11L
                && "New label".equals(row.getPositionName())));
    }

    @Test void positionBatchDeletionUsesSelectedIds() {
        var ids = new ValidateList<>(List.of(11L, 23L));
        denied(() -> position.batchDelete(ids), "*");
        StaffTestIdentity.login(9, true, null);
        assertTrue(position.batchDelete(new ValidateList<>()).getOk());
        verifyNoInteractions(positions);
        assertTrue(position.batchDelete(ids).getOk());
        verify(positions).deleteBatchIds(List.of(11L, 23L));
    }

    @Test void singlePositionDeletionUsesOnlyRequestedId() {
        denied(() -> position.batchDelete(23L), "*");
        StaffTestIdentity.login(9, true, null);
        assertTrue(position.batchDelete(23L).getOk());
        verify(positions).deleteById(23L);
    }
}
