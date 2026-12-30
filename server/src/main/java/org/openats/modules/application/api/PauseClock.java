package org.openats.modules.application.api;

/** Apply the actual recorded pause interval in the same transaction as the stage action. */
public interface PauseClock {
    void synchronize(Long company, Long visit, Long pause);
}
