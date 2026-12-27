package org.openats.modules.recruiting.api;

import java.util.List;

/** Verified effective grants. Writes serialize with revocation for the same company. */
public interface OpeningAccess {
    record Grant(Long id, Long department, boolean manager, List<String> actions, List<String> fields) {
        public boolean permits(Long dept, String action) {
            return (department == null || department.equals(dept)) && actions.contains(action);
        }
    }
    List<Grant> grants(Long company, Long employee);
    boolean lockForWrite(Long company, Long department, Long actor, Long owner);
}
