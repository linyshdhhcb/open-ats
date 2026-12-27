package org.openats.modules.auth.login.service;

import lombok.RequiredArgsConstructor;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.organization.api.EmployeeChanged;
import org.springframework.transaction.event.TransactionalEventListener;

/** 停用、删除、改密在提交成功后撤销全部设备的会话，回滚时不执行。 */
@RequiredArgsConstructor
public class StaffSessionRevocation {
    private final StaffSessions sessions;

    @TransactionalEventListener(fallbackExecution = true)
    public void onEmployeeChanged(EmployeeChanged change) {
        if (change.revokeSessions()) sessions.revokeAll(change.employeeId());
    }
}
