package org.openats.modules.auth.login.cache;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginCacheTest {
    @Mock EmployeeDirectory directory;
    @InjectMocks LoginCache cache;

    @Test
    void loadsActiveEmployeeWithDepartment() {
        var profile = new EmployeeProfile();
        profile.setEmployeeId(42L);
        profile.setDepartmentId(7L);
        profile.setDisabledFlag(false);
        profile.setDeletedFlag(false);
        when(directory.findById(42L)).thenReturn(profile);
        when(directory.departmentName(7L)).thenReturn("Test team");
        var employee = cache.getRequestEmployee(42L);
        assertEquals(42L, employee.getUserId());
        assertEquals("Test team", employee.getDepartmentName());
    }

    @Test
    void neverLoadsSessionDetailsForMissingDisabledOrDeletedEmployees() {
        var disabled = new EmployeeProfile();
        disabled.setDisabledFlag(true);
        var deleted = new EmployeeProfile();
        deleted.setDeletedFlag(true);
        when(directory.findById(42L)).thenReturn(null, disabled, deleted);
        for (int i = 0; i < 3; i++) assertNull(cache.getRequestEmployee(42L));
        verify(directory, never()).departmentName(any());
    }
}
