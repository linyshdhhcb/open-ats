package org.openats.modules.candidate.api;

import java.util.List;
import java.util.Map;

/** Only for application workflows that have already checked the opening and reference. */
public interface CandidateMaterials {
    record Submission(String name, String phone, String email, String resumeText) {}
    record Saved(Long candidateId, Long resumeId) {}
    record Snapshot(String name, int resumeVersion, String phone, String email, String resumeText) {}

    Saved append(Long company, Long actor, Long candidate, Submission input);
    Map<Long, Snapshot> snapshots(Long company, List<Long> resumeIds, boolean contact);
}
