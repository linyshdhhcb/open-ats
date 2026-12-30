package org.openats.modules.notification.api;

import java.time.LocalDate;

public interface WorkMessages {
    record Reminder(Long company, String key, Long owner, LocalDate day, Long actor, String request) {}
    boolean enqueue(Reminder reminder);
}
