package org.openats.common.model;

/** Read-only view of the authenticated employee. Anonymous requests and background tasks have no actor. */
@FunctionalInterface
public interface CurrentStaff {
    RequestUser currentStaff();

    default boolean has(String permission) {
        return false;
    }

    default Long currentStaffId() {
        var staff = currentStaff();
        return staff == null ? null : staff.getUserId();
    }
}
