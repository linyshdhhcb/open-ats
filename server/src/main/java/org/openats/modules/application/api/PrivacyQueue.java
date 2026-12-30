package org.openats.modules.application.api;

import java.time.Instant;
import java.util.List;

/** Only an authorized minimal work item crosses into workbench, never an identity or an attachment. */
public interface PrivacyQueue {
    record Task(Long request, Long version, Long owner, Instant due, boolean done, boolean retention) {}
    List<Task> current(Long company, Long actor, boolean team);
}
