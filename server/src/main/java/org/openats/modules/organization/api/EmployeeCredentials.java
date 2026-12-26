package org.openats.modules.organization.api;

/** Login checks without disclosing the stored credential or loading policy in directory lookups. */
public interface EmployeeCredentials {
    boolean matchesPassword(Long employeeId, String password);
}
