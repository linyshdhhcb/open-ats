package org.openats.modules.auth.login.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoginServiceTest {
    private final LoginService service = new LoginService();

    @Test void acceptsStaffSession() {
        assertEquals(42L, service.getEmployeeIdByLoginId("1:42"));
    }

    @Test void rejectsUnknownAndRetiredSessions() {
        for (String id : new String[]{null, "S:legacy:42", "2:42", "1:-1", "1:0", "1:abc", "1:2:3"}) {
            assertNull(service.getEmployeeIdByLoginId(id));
        }
    }
}
