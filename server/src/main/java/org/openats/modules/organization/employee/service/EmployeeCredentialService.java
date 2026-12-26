package org.openats.modules.organization.employee.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmployeeCredentialService implements EmployeeCredentials {
    private final EmployeeMapper employees;
    private final EmployeePasswords passwords;

    @Override
    public boolean matchesPassword(Long id, String password) {
        var account = employees.selectById(id);
        return account != null && Boolean.FALSE.equals(account.getDisabledFlag())
                && Boolean.FALSE.equals(account.getDeletedFlag())
                && passwords.matches(EmployeeService.generateSaltPassword(password, account.getEmployeeUid()), account.getLoginPwd());
    }
}
