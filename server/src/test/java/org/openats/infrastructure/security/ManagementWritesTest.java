package org.openats.infrastructure.security;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.validation.ValidateList;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.openats.modules.auth.security.controller.SecurityPolicyController;
import org.openats.modules.auth.security.mapper.LoginFailMapper;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.notification.message.controller.MessageAdminController;
import org.openats.modules.notification.message.dto.MessageSendDTO;
import org.openats.modules.notification.message.entity.MessageEntity;
import org.openats.modules.notification.message.enums.MessageTypeEnum;
import org.openats.modules.notification.message.mapper.MessageMapper;
import org.openats.modules.notification.message.repository.MessageRepository;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.permission.role.controller.RoleController;
import org.openats.modules.permission.role.dto.RoleCreateDTO;
import org.openats.modules.permission.role.entity.RoleEntity;
import org.openats.modules.permission.role.mapper.RoleDataScopeMapper;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.role.service.RoleGrantGuard;
import org.openats.modules.permission.role.service.RoleService;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Real method authorization and services, with no database or delivery side effects. */
@SpringJUnitWebConfig(ManagementWritesTest.Setup.class)
@MockitoBean(types = {StaffSessions.class, EmployeeDirectory.class, EmployeeAccess.class,
        SecurityPolicy.class, RoleDataScopeMapper.class})
class ManagementWritesTest {
    @EnableWebMvc
    @Import({StaffAuthenticationConfiguration.class, RoleController.class, RoleService.class, RoleGrantGuard.class,
            MessageAdminController.class, MessageService.class, SecurityPolicyController.class, LoginAttemptService.class})
    static class Setup {}

    @Autowired RoleController role;
    @Autowired MessageAdminController messages;
    @Autowired SecurityPolicyController security;
    @MockitoBean RoleMapper roles;
    @MockitoBean RoleMenuMapper menus;
    @MockitoBean RoleEmployeeMapper members;
    @MockitoBean MessageMapper inbox;
    @MockitoBean MessageRepository outbox;
    @MockitoBean LoginFailMapper failures;

    @BeforeEach void staff() { StaffTestIdentity.login(7L, false, null); }
    @AfterEach void clear() { StaffTestIdentity.clear(); }

    @Test void createRoleChecksUniqueness() {
        var form = new RoleCreateDTO();
        form.setRoleName("Reviewer");
        form.setRoleCode("review");
        assertThrows(AccessDeniedException.class, () -> role.addRole(form));
        verifyNoInteractions(roles);

        StaffTestIdentity.login(7L, false, null, "system:role:add");
        when(roles.getByRoleName("Reviewer")).thenReturn(new RoleEntity()).thenReturn(null);
        when(roles.getByRoleCode("review")).thenReturn(new RoleEntity()).thenReturn(null);
        assertFalse(role.addRole(form).getOk());
        assertFalse(role.addRole(form).getOk());
        verify(roles, never()).insert(any(RoleEntity.class));
        assertTrue(role.addRole(form).getOk());
        verify(roles).insert(argThat((RoleEntity row) -> "Reviewer".equals(row.getRoleName())
                && "review".equals(row.getRoleCode()) && row.getRoleId() == null));
        verifyNoInteractions(members, menus);
    }

    @Test void deleteRoleRequiresFreshGrantsAndNoMembers() {
        StaffTestIdentity.login(7L, false, null, "system:role:delete");
        assertThrows(AccessDeniedException.class, () -> role.deleteRole(11L));
        var order = inOrder(members);
        order.verify(members).lockGrantChanges();
        order.verify(members).selectRoleIdByEmployeeId(7L);
        verifyNoInteractions(roles, menus);

        StaffTestIdentity.login(7L, true, null);
        when(roles.selectById(11L)).thenReturn(new RoleEntity());
        when(members.existsByRoleId(11L)).thenReturn(7).thenReturn(null);
        assertFalse(role.deleteRole(11L).getOk());
        verify(roles, never()).deleteById(anyLong());
        verify(members, never()).deleteByRoleId(any());
        verifyNoInteractions(menus);
        assertTrue(role.deleteRole(11L).getOk());
        verify(roles).deleteById(11L);
        verify(members).deleteByRoleId(11L);
        verify(menus).deleteByRoleId(11L);
    }

    private static MessageSendDTO message(Long recipient) {
        var dto = new MessageSendDTO();
        dto.setReceiverUserType(UserTypeEnum.ADMIN_EMPLOYEE.getValue());
        dto.setReceiverUserId(recipient);
        dto.setMessageType(MessageTypeEnum.MAIL.getValue());
        dto.setTitle("Fixture");
        dto.setContent("Synthetic message");
        return dto;
    }

    @Test void sendOnlyToSelectedRecipients() {
        var batch = new ValidateList<>(List.of(message(11L), message(19L)));
        assertThrows(AccessDeniedException.class, () -> messages.sendMessages(batch));
        StaffTestIdentity.login(7L, false, null, "system:message:send");
        var invalid = new ValidateList<>(List.of(message(11L), message(null)));
        var error = assertThrowsExactly(RuntimeException.class, () -> messages.sendMessages(invalid));
        assertTrue(error.getMessage().contains("接收者id不能为空"));
        verifyNoInteractions(outbox, inbox);

        assertTrue(messages.sendMessages(batch).getOk());
        verify(outbox).saveBatch(argThat(rows -> rows.stream().map(MessageEntity::getReceiverUserId)
                .toList().equals(List.of(11L, 19L)) && rows.stream().allMatch(row ->
                UserTypeEnum.ADMIN_EMPLOYEE.getValue().equals(row.getReceiverUserType()))));
        verifyNoMoreInteractions(outbox, inbox);
    }

    @Test void deleteOnlySelectedMessage() {
        assertThrows(AccessDeniedException.class, () -> messages.delete(53L));
        StaffTestIdentity.login(7L, false, null, "system:message:delete");
        assertFalse(messages.delete(null).getOk());
        verifyNoInteractions(inbox, outbox);
        assertTrue(messages.delete(53L).getOk());
        verify(inbox).deleteOrdinary(53L);
        verifyNoMoreInteractions(inbox, outbox);
    }

    @Test void onlyAdminClearsSelectedFailures() {
        var ids = new ValidateList<>(List.of(17L, 31L));
        assertThrows(AccessDeniedException.class, () -> security.batchDelete(ids));
        StaffTestIdentity.login(7L, true, null);
        assertTrue(security.batchDelete(new ValidateList<>()).getOk());
        verifyNoInteractions(failures);
        assertTrue(security.batchDelete(ids).getOk());
        verify(failures).deleteBatchIds(List.of(17L, 31L));
        verifyNoMoreInteractions(failures);
    }
}
