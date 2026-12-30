package org.openats.modules.opening.api;

/** Resolves a company-specific published revision. Omitting the ID selects the company's default flow v1. */
public interface FlowCatalog {
    record Revision(Long id, Integer number, String name, boolean published) {}
    Revision revision(Long company, Long id);
    java.util.Map<Long, Revision> revisions(Long company, java.util.List<Long> ids);
}
