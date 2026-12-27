package org.openats.modules.system.security.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.modules.system.api.SecurityPolicyDTO;
import org.openats.modules.system.config.enums.ConfigKeyEnum;
import org.openats.modules.system.config.service.ConfigService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityPolicyServiceTest {
    @Mock ConfigService config;
    @InjectMocks SecurityPolicyService policy;

    @Test
    void onlyApplyPolicyAfterSuccessfulPersistence() {
        var input = new SecurityPolicyDTO();
        input.setTwoFactorLoginEnabled(true);
        input.setLoginActiveTimeoutMinutes(7);
        when(config.updateValueByKey(eq(ConfigKeyEnum.LEVEL3_PROTECT_CONFIG), anyString()))
                .thenReturn(ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST)).thenReturn(ApiResponse.ok());
        assertFalse(policy.updateSecurityPolicy(input).getOk());
        assertFalse(policy.isTwoFactorLoginEnabled());
        assertEquals(-1, policy.getLoginActiveTimeoutSeconds());
        assertTrue(policy.updateSecurityPolicy(input).getOk());
        assertTrue(policy.isTwoFactorLoginEnabled());
        assertEquals(420, policy.getLoginActiveTimeoutSeconds());
        input.setLoginActiveTimeoutMinutes(0);
        assertTrue(policy.updateSecurityPolicy(input).getOk());
        assertEquals(-1, policy.getLoginActiveTimeoutSeconds());
    }
}
