package org.openats.modules.organization.api;

import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;

/** Credential operations needed by the employee lifecycle. */
public interface EmployeePasswords {
    String randomPassword();
    String encode(String saltedPassword);
    boolean matches(String saltedPassword, String encoded);
    ApiResponse<String> validatePasswordComplexity(String password);
    ApiResponse<String> validatePasswordRepeatTimes(RequestUser user, String saltedPassword);
    void saveUserChangePasswordLog(RequestUser user, String newHash, String previousHash);
}
