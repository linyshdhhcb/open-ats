package org.openats.infrastructure.security.session;

import org.openats.common.enums.LoginDeviceEnum;

/** 内部员工会话。权限由业务模块实时判定，不随令牌保存。 */
public interface StaffSessions {

    String issue(long employeeId, LoginDeviceEnum device);

    long authenticate(String token);

    void logout(String token);

    void revokeAll(long employeeId);
}
