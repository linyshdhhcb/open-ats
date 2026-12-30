package org.openats.modules.recruiting.api;

import java.util.List;

/** Verified effective grants. Writes serialize with revocation for the same company. */
public interface OpeningAccess {
    record Reviewer(Long assignmentId, Long employeeId, String name) {}
    List<Reviewer> reviewers(Long company, Long department);
    record Grant(Long id, Long department, boolean manager, List<String> actions, List<String> fields) {
        public boolean permits(Long dept, String action) {
            return (department == null || department.equals(dept)) && actions.contains(action);
        }
    }
    boolean lockIntakeOwner(Long company, Long department, Long owner);
    java.util.Map<Long, Grant> activeAssignments(Long company, List<Long> ids);
    List<Grant> grants(Long company, Long employee);
    boolean lockForWrite(Long company, Long department, Long actor, Long owner);

    /** Lock one company then its active employees in ID order. Call before any opening locks.
     *  This is a scope precondition only; each operation still requires a complete effective grant.
     */
    boolean lockForWrite(Long company, List<Long> departments, List<Long> owners);
}
