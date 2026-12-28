package org.openats.modules.application.api;

public interface FlowLookup {
    record Revision(Long id, Integer number, String name, boolean published) {}
    Revision revision(Long company, Long id);
    java.util.Map<Long, Revision> revisions(Long company, java.util.List<Long> ids);
}
