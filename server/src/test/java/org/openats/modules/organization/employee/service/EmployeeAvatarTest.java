package org.openats.modules.organization.employee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.file.api.AvatarFiles;
import org.openats.modules.organization.api.EmployeeChanged;
import org.openats.modules.organization.employee.dto.EmployeeAvatarUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeProfileUpdateDTO;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeAvatarTest {
    @Mock AvatarFiles files;
    @Mock EmployeeMapper mapper;
    @Mock ApplicationEventPublisher events;
    @Spy PermissionChecker permission = new PermissionChecker();
    @InjectMocks EmployeeService service;

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    @Test
    void ordinaryProfileUpdatesDoNotWriteAvatarUrlsOrKeys() throws Exception {
        var json = new ObjectMapper();
        assertThrows(com.fasterxml.jackson.databind.JsonMappingException.class, () -> json.readValue("""
                {"actualName":"Test","avatar":"/support/file/avatar"}
                """, EmployeeProfileUpdateDTO.class));
        var form = json.readValue("{\"actualName\":\"Test\"}", EmployeeProfileUpdateDTO.class);
        form.setEmployeeId(42L);
        when(mapper.selectById(42L)).thenReturn(new EmployeeEntity());
        assertTrue(service.updateCenter(form).getOk());
        verify(mapper).updateById(argThat((EmployeeEntity row) ->
                "Test".equals(row.getActualName()) && row.getAvatar() == null));
    }

    @Test
    void administratorCannotBindSomeoneElsesFile() {
        StaffTestIdentity.login(42L, true, null);
        var form = new EmployeeAvatarUpdateDTO();
        form.setEmployeeId(42L);
        form.setAvatar("private/common/photo.png");
        when(files.ownsAvatar(form.getAvatar())).thenReturn(false);
        assertFalse(service.updateAvatar(form).getOk());
        verifyNoInteractions(mapper, events);
    }

    @Test
    void onlyCurrentEmployeeCanBindTheirOwnImage() {
        StaffTestIdentity.login(42L, false, null);
        var form = new EmployeeAvatarUpdateDTO();
        form.setAvatar("private/common/photo.png");
        form.setEmployeeId(43L);
        assertFalse(service.updateAvatar(form).getOk());
        verifyNoInteractions(files, mapper, events);

        form.setEmployeeId(42L);
        when(files.ownsAvatar(form.getAvatar())).thenReturn(true);
        when(mapper.selectById(42L)).thenReturn(new EmployeeEntity());
        assertTrue(service.updateAvatar(form).getOk());
        verify(mapper).updateById(argThat((EmployeeEntity entity) ->
                entity.getEmployeeId().equals(42L) && entity.getAvatar().equals(form.getAvatar())));
        verify(events).publishEvent(new EmployeeChanged(42L, false));
    }
}
