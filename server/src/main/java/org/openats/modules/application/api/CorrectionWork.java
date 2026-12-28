package org.openats.modules.application.api;

import java.util.List;

public interface CorrectionWork {
    record Impact(String type, Long id, Long version, String status) {}
    List<Impact> impacts(Long company, Long application);
}
