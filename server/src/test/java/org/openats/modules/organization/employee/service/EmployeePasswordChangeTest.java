package org.openats.modules.organization.employee.service;

import java.util.HashMap;
import java.util.List;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.modules.organization.api.EmployeeChanged;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.organization.employee.dto.EmployeePasswordUpdateDTO;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.openats.modules.organization.employee.repository.EmployeeRepository;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeePasswordChangeTest {
    @Mock EmployeeMapper mapper;
    @Mock EmployeeRepository employees;
    @Mock EmployeePasswords passwords;
    @Mock ApplicationEventPublisher events;
    @Spy PermissionChecker permission = new PermissionChecker();
    @InjectMocks EmployeeService service;

    @AfterEach void clear() { StaffTestIdentity.clear(); }

    private StaffPrincipal actor(boolean admin, String... permissions) {
        return StaffTestIdentity.login(42L, admin, null, permissions);
    }

    private void target(long id, Boolean admin) {
        var target = new EmployeeEntity();
        target.setEmployeeId(id);
        target.setEmployeeUid("fixture");
        target.setLoginPwd("old-hash");
        target.setAdministratorFlag(admin);
        when(mapper.selectById(id)).thenReturn(target);
    }

    private EmployeePasswordUpdateDTO change(long id) {
        var form = new EmployeePasswordUpdateDTO();
        form.setEmployeeId(id);
        form.setOldPassword("old-input");
        form.setNewPassword("new-input");
        return form;
    }

    @Test void statusChangeNotifiesOnlyTheUpdatedEmployee() {
        var target = new EmployeeEntity();
        target.setDisabledFlag(false);
        assertFalse(service.updateDisableFlag(42L).getOk());
        verifyNoInteractions(events);
        when(mapper.selectById(7L)).thenReturn(target);
        assertTrue(service.updateDisableFlag(7L).getOk());
        var order = inOrder(mapper, events);
        order.verify(mapper).updateDisableFlag(7L, true);
        order.verify(events).publishEvent(new EmployeeChanged(7L, true));
        verifyNoMoreInteractions(events);
    }

    @Test void batchDeletionStillNotifiesEveryEmployeeWhenRevocationFails() {
        var ids = List.of(7L, 42L, 66L);
        when(employees.listByIds(ids)).thenReturn(List.of(new EmployeeEntity(), new EmployeeEntity(), new EmployeeEntity()));
        var failure = new IllegalStateException("fixture");
        doThrow(failure).when(events).publishEvent(new EmployeeChanged(7L, true));
        doThrow(new IllegalStateException("later")).when(events).publishEvent(new EmployeeChanged(42L, true));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.batchUpdateDeleteFlag(ids)));
        var order = inOrder(employees, events);
        order.verify(employees).updateBatchById(argThat(rows -> rows.stream().allMatch(row -> Boolean.TRUE.equals(row.getDeletedFlag()))
                && rows.stream().map(EmployeeEntity::getEmployeeId).toList().equals(ids)));
        for (var id : ids) order.verify(events).publishEvent(new EmployeeChanged(id, true));
        verifyNoMoreInteractions(events);
    }

    @Test void resetRequiresAStaffActorAndTheResetAction() {
        assertFalse(service.resetPassword(7L).getOk());
        actor(false);
        assertFalse(service.resetPassword(7L).getOk());
        var previous = actor(true);
        SecurityContextHolder.clearContext();
        assertFalse(service.resetPassword(7L).getOk());
        assertFalse(service.updatePassword(previous, change(42L)).getOk());
        verifyNoInteractions(mapper, passwords, events);
    }

    @Test void delegatedResetRejectsPrivilegedAndUnclassifiedTargetsBeforeGeneratingACredential() {
        actor(false, "system:employee:password:reset");
        for (Boolean admin : new Boolean[]{true, null}) {
            target(7L, admin);
            assertFalse(service.resetPassword(7L).getOk());
        }
        verifyNoInteractions(passwords, events);
    }

    @Test void delegatedResetOfEmployeeAndAdministratorResetOfAdministratorRevokeOnlyTheTarget() {
        when(passwords.randomPassword()).thenReturn("generated-fixture");
        when(passwords.encode("generated-fixture_FIXTURE_fixture")).thenReturn("new-hash");
        for (boolean admin : new boolean[]{false, true}) {
            if (admin) actor(true);
            else actor(false, "system:employee:password:reset");
            target(7L, admin);
            when(mapper.updatePassword(7L, "old-hash", admin, "new-hash")).thenReturn(1);
            assertEquals("generated-fixture", service.resetPassword(7L).getData());
        }
        verify(events, times(2)).publishEvent(new EmployeeChanged(7L, true));
    }

    @Test void selfChangeRejectsAnotherTargetAndWrongOldPasswordWithoutWrites() {
        var actor = actor(false);
        assertFalse(service.updatePassword(actor, change(7L)).getOk());
        verifyNoInteractions(mapper, passwords, events);

        target(42L, false);
        assertFalse(service.updatePassword(actor, change(42L)).getOk());
        verify(mapper).selectById(42L);
        verifyNoMoreInteractions(mapper);
        verifyNoInteractions(events);
    }

    @Test void successfulSelfChangeSavesHistoryAndRevokesOwnSessions() {
        var actor = actor(false);
        target(42L, false);
        when(passwords.matches("old-input_FIXTURE_fixture", "old-hash")).thenReturn(true);
        when(passwords.validatePasswordComplexity("new-input")).thenReturn(ApiResponse.ok());
        when(passwords.validatePasswordRepeatTimes(actor, "new-input_FIXTURE_fixture")).thenReturn(ApiResponse.ok());
        when(passwords.encode("new-input_FIXTURE_fixture")).thenReturn("new-hash");
        when(mapper.updatePassword(42L, "old-hash", null, "new-hash")).thenReturn(1);
        assertTrue(service.updatePassword(actor, change(42L)).getOk());
        verify(passwords).saveUserChangePasswordLog(actor, "new-hash", "old-hash");
        verify(events).publishEvent(new EmployeeChanged(42L, true));
    }

    @Test void resetDoesNotDiscloseTemporaryPasswordOrRevokeSessionsWhenAccountChangedConcurrently() {
        actor(true);
        target(7L, false);
        when(passwords.randomPassword()).thenReturn("generated-fixture");
        when(passwords.encode("generated-fixture_FIXTURE_fixture")).thenReturn("new-hash");
        var result = service.resetPassword(7L);
        assertFalse(result.getOk());
        assertNull(result.getData());
        verify(mapper).updatePassword(7L, "old-hash", false, "new-hash");
        verifyNoInteractions(events);
    }

    @Test void credentialWriteBindsTheVerifiedHashAndResetTargetPrivilegeInTheUpdate() throws Exception {
        String resource = "mapper/organization/employee/EmployeeMapper.xml";
        var config = new Configuration();
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, config, resource, config.getSqlFragments()).parse();
        }
        var statement = config.getMappedStatement(EmployeeMapper.class.getName() + ".updatePassword");
        var params = new HashMap<String, Object>();
        for (Boolean admin : new Boolean[]{true, false, null}) {
            params.put("expectedAdministrator", admin);
            var bound = statement.getBoundSql(params);
            String sql = bound.getSql().replaceAll("\\s+", " ");
            assertTrue(sql.contains("WHERE employee_id = ? AND login_pwd = ?"));
            assertEquals(admin != null, sql.contains("AND administrator_flag = ?"));
            assertEquals(admin == null ? List.of("password", "employeeId", "expectedHash") :
                            List.of("password", "employeeId", "expectedHash", "expectedAdministrator"),
                    bound.getParameterMappings().stream().map(ParameterMapping::getProperty).toList());
        }
    }
}
