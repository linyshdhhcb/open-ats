package org.openats.modules.opening.api;

public interface FlowUsage {
    boolean accepting(Long company, Long revision);
    boolean mayBind(Long company, Long opening);
}
