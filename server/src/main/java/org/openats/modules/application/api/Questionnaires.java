package org.openats.modules.application.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Collection;
import java.util.Map;

/** Callers must first authorize the specific intake or scoring assignment. */
public interface Questionnaires {
    record Snapshot(Long formRevisionId, int revision, JsonNode definition) {}
    Map<Long, Snapshot> snapshots(Long company, String kind, Collection<Long> revisions);
    String answers(String kind, Snapshot form, Long expectedId, JsonNode input, boolean submit);
    JsonNode read(String json);
}
