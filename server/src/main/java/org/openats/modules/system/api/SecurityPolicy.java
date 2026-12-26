package org.openats.modules.system.api;

import org.openats.common.response.ApiResponse;

/** Security settings only. Other modules never receive the generic configuration store. */
public interface SecurityPolicy {
    boolean isTwoFactorLoginEnabled();
    int getLoginFailMaxTimes();
    int getLoginFailLockSeconds();
    int getLoginActiveTimeoutSeconds();
    boolean isPasswordComplexityEnabled();
    int getRegularChangePasswordDays();
    int getRegularChangePasswordNotAllowRepeatTimes();
    long getMaxUploadFileSizeMb();
    boolean isFileDetectFlag();
    String currentConfiguration();
    ApiResponse<String> updateSecurityPolicy(SecurityPolicyDTO form);
}
