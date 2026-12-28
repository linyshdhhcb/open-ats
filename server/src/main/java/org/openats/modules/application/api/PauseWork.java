package org.openats.modules.application.api;

import java.util.List;

/** Only metadata for the authorized visit. Fail closed when a dependency cannot be inspected. */
public interface PauseWork {
    record Disposition(String type, Long id, Long version, String decision, Long handlerAssignmentId) {}
    String type();
    List<Disposition> inspect(Long company, Long visit, Long version, Long assignment);
}
