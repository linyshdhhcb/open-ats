package org.openats.infrastructure.security.authorization;

import java.security.Principal;
import lombok.Getter;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.RequestUser;

/** Immutable request identity. No profile, credentials or session token are retained. */
@Getter
public final class StaffPrincipal implements RequestUser, Principal {
    private final Long userId;
    private final String userName;
    private final String avatar;
    private final Boolean administratorFlag;
    private final String ip;
    private final String userAgent;

    public StaffPrincipal(long employeeId, String userName, String avatar, boolean administrator,
                          String ip, String userAgent) {
        if (employeeId <= 0) throw new IllegalArgumentException("Invalid employee ID");
        this.userId = employeeId;
        this.userName = userName;
        this.avatar = avatar;
        this.administratorFlag = administrator;
        this.ip = ip;
        this.userAgent = userAgent;
    }

    @Override
    public UserTypeEnum getUserType() {
        return UserTypeEnum.ADMIN_EMPLOYEE;
    }

    @Override
    public String getName() {
        return userId.toString();
    }
}
