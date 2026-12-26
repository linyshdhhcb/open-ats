package org.openats.modules.organization.employee.service;

import org.junit.jupiter.api.Test;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeCredentialServiceTest {
    private final EmployeeMapper mapper = mock(EmployeeMapper.class);
    private final EmployeePasswords passwords = mock(EmployeePasswords.class);
    private final EmployeeCredentialService verifier = new EmployeeCredentialService(mapper, passwords);

    @Test
    void verifiesActiveAccountUsingItsOwnUid() {
        EmployeeEntity account = new EmployeeEntity();
        account.setEmployeeUid("AbC");
        account.setLoginPwd("test-hash");
        account.setDisabledFlag(false);
        account.setDeletedFlag(false);
        when(mapper.selectById(42L)).thenReturn(account);
        when(passwords.matches("input_ABC_abc", "test-hash")).thenReturn(true);

        assertTrue(verifier.matchesPassword(42L, "input"));
        assertFalse(verifier.matchesPassword(42L, "mismatch"));
    }

    @Test
    void neverDelegatesForMissingDisabledOrDeletedAccounts() {
        assertFalse(verifier.matchesPassword(42L, "input"));
        EmployeeEntity account = new EmployeeEntity();
        when(mapper.selectById(42L)).thenReturn(account);
        account.setDisabledFlag(true);
        account.setDeletedFlag(false);
        assertFalse(verifier.matchesPassword(42L, "input"));
        account.setDisabledFlag(false);
        account.setDeletedFlag(true);
        assertFalse(verifier.matchesPassword(42L, "input"));
        verifyNoInteractions(passwords);
    }
}
