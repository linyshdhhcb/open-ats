package org.openats.infrastructure.security.authorization;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;

/** Loads the current staff identity after the session has been verified. */
@FunctionalInterface
public interface StaffIdentityLoader {
    Authentication load(long employeeId, HttpServletRequest request);
}
