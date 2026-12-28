package org.openats.modules.recruiting.api;

/** Returns the current authorized R02 assignment ID, or null. Never grants business-data access. */
public interface ConfigurationAccess {
    Long configurationGrant(Long company, String action);
    boolean configurationDepartment(Long company, String action, Long department);

    /** Requires the caller's write transaction. Lock before changing templates or flow definitions. */
    Long lockConfigurationGrant(Long company, String action);
}
