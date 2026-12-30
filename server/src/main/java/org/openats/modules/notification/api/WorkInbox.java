package org.openats.modules.notification.api;

import java.util.List;

/** Only actionable items that the recipient still owns. */
public interface WorkInbox {
    List<String> visibleKeys(Long employeeId);
}
