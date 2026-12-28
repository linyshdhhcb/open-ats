package org.openats.modules.application.service;

/** Optional brake. All configured gates must allow dynamic intake. */
public interface DynamicIntake {
    boolean enabled();
}
