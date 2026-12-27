package org.openats.infrastructure.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.enums.UserTypeEnum;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.audit.operation.controller.AuditLogController;
import org.openats.modules.audit.operation.dto.OperateLogQueryDTO;
import org.openats.modules.audit.operation.service.OperateLogService;
import org.openats.modules.auth.history.controller.LoginLogController;
import org.openats.modules.auth.history.dto.LoginLogQueryDTO;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.notification.message.controller.MessageController;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.organization.employee.controller.EmployeeController;
import org.openats.modules.organization.employee.dto.EmployeeAvatarUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeePasswordUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeProfileUpdateDTO;
import org.openats.modules.organization.employee.service.EmployeeService;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.table.controller.TableColumnController;
import org.openats.modules.system.table.dto.TableColumnUpdateDTO;
import org.openats.modules.system.table.service.TableColumnService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Verify the scope handed to each service by the real self-service controllers. */
@ExtendWith(MockitoExtension.class)
class PersonalAccessTest {
    private static final Long OTHER = 999L;
    private static final UserTypeEnum STAFF = UserTypeEnum.ADMIN_EMPLOYEE;

    @Spy PermissionChecker identity = new PermissionChecker();
    @Mock LoginLogService loginLogs;
    @Mock OperateLogService auditLogs;
    @Mock MessageService messages;
    @Mock EmployeeService employees;
    @Mock TableColumnService columns;
    @InjectMocks LoginLogController loginLog;
    @InjectMocks AuditLogController auditLog;
    @InjectMocks MessageController inbox;
    @InjectMocks EmployeeController employee;
    @InjectMocks TableColumnController table;

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    @ParameterizedTest
    @CsvSource({"201,false", "302,true"})
    void personalHistoryOverridesBothUserFields(Long id, boolean admin) {
        StaffTestIdentity.login(id, admin, null);
        var login = new LoginLogQueryDTO();
        login.setUserId(OTHER);
        login.setUserType(9);
        var audit = new OperateLogQueryDTO();
        audit.setOperateUserId(OTHER);
        audit.setOperateUserType(9);

        loginLog.queryByPageLogin(login);
        auditLog.queryByPageLogin(audit);

        verify(loginLogs).queryByPage(argThat(q ->
                id.equals(q.getUserId()) && STAFF.getValue().equals(q.getUserType())));
        verify(auditLogs).queryByPage(argThat(q ->
                id.equals(q.getOperateUserId()) && STAFF.getValue().equals(q.getOperateUserType())));
        verifyNoMoreInteractions(loginLogs, auditLogs);
    }

    @ParameterizedTest
    @CsvSource({"201,false", "302,true"})
    void inboxAlwaysUsesTheCurrentRecipient(Long id, boolean admin) {
        StaffTestIdentity.login(id, admin, null);
        var query = new MessageQueryDTO();
        query.setReceiverUserId(OTHER);
        query.setReceiverUserType(9);
        when(messages.getUnreadCount(STAFF, id)).thenReturn(3L);

        assertTrue(inbox.query(query).getOk());
        assertEquals(3L, inbox.getUnreadCount().getData());
        assertTrue(inbox.updateReadFlag(77L).getOk());

        verify(messages).query(argThat(q ->
                id.equals(q.getReceiverUserId()) && STAFF.getValue().equals(q.getReceiverUserType())));
        verify(messages).getUnreadCount(STAFF, id);
        verify(messages).updateReadFlag(77L, STAFF, id);
        verifyNoMoreInteractions(messages);
    }

    @Test
    void inboxWithoutAnIdentityDoesNotReadOrMarkMessages() {
        StaffTestIdentity.clear();
        var query = new MessageQueryDTO();
        query.setReceiverUserId(OTHER);
        query.setReceiverUserType(STAFF.getValue());

        assertFalse(inbox.query(query).getOk());
        assertFalse(inbox.getUnreadCount().getOk());
        assertFalse(inbox.updateReadFlag(77L).getOk());
        verifyNoInteractions(messages);
    }

    @ParameterizedTest
    @CsvSource({"201,false", "302,true"})
    void personalChangesOverrideTheSubmittedEmployeeId(Long id, boolean admin) {
        var actor = StaffTestIdentity.login(id, admin, null);
        var profile = new EmployeeProfileUpdateDTO();
        profile.setEmployeeId(OTHER);
        var avatar = new EmployeeAvatarUpdateDTO();
        avatar.setEmployeeId(OTHER);
        var password = new EmployeePasswordUpdateDTO();
        password.setEmployeeId(OTHER);

        employee.updateCenter(profile);
        employee.updateAvatar(avatar);
        employee.updatePassword(password);

        verify(employees).updateCenter(argThat(form -> id.equals(form.getEmployeeId())));
        verify(employees).updateAvatar(argThat(form -> id.equals(form.getEmployeeId())));
        verify(employees).updatePassword(same(actor), argThat(form -> id.equals(form.getEmployeeId())));
        verifyNoMoreInteractions(employees);
    }

    @ParameterizedTest
    @CsvSource({"201,false", "302,true"})
    void columnPreferencesAreBoundToActorAndTable(Long id, boolean admin) {
        var actor = StaffTestIdentity.login(id, admin, null);
        var change = new TableColumnUpdateDTO();
        change.setTableId(12);

        table.getColumns(12);
        table.updateTableColumn(change);
        table.deleteTableColumn(12);

        verify(columns).getTableColumns(actor, 12);
        verify(columns).updateTableColumns(same(actor), argThat(form -> Integer.valueOf(12).equals(form.getTableId())));
        verify(columns).deleteTableColumn(actor, 12);
        verifyNoMoreInteractions(columns);
    }
}
