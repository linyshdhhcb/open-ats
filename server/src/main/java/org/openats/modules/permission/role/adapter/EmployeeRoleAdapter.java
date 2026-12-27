package org.openats.modules.permission.role.adapter;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.openats.modules.organization.api.EmployeeRoles;
import org.openats.modules.permission.role.entity.RoleEmployeeEntity;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.service.RoleGrantGuard;
import org.openats.modules.permission.role.repository.RoleEmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeRoleAdapter implements EmployeeRoles {
    private final RoleEmployeeMapper memberships;
    private final RoleEmployeeRepository writes;
    private final RoleGrantGuard grantGuard;

    @Override
    public List<Assignment> findAssignments(List<Long> employeeIds) {
        if (employeeIds.isEmpty()) return List.of();
        return memberships.selectRoleByEmployeeIdList(employeeIds).stream()
                .map(row -> new Assignment(row.getEmployeeId(), row.getRoleId(), row.getRoleName()))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void assign(Long employeeId, List<Long> roleIds) {
        grantGuard.lock();
        grantGuard.requireAction("system:employee:add");
        if (roleIds == null || roleIds.isEmpty()) return;
        var added = new LinkedHashSet<>(roleIds);
        grantGuard.requireAddMembers(List.of(employeeId), added);
        insert(employeeId, added);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void replace(Long employeeId, List<Long> roleIds) {
        grantGuard.lock();
        grantGuard.requireAction("system:employee:update");
        if (roleIds == null) return; // Omitted by a profile-only client.
        var previous = new LinkedHashSet<>(memberships.selectRoleIdByEmployeeId(employeeId));
        var added = new LinkedHashSet<>(roleIds);
        added.removeAll(previous);
        var removed = new LinkedHashSet<>(previous);
        removed.removeAll(roleIds);
        if (added.isEmpty() && removed.isEmpty()) return;
        // A full replacement must not discard assignments hidden from a profile-only editor.
        grantGuard.requireAction("system:employee:role:query");
        if (!added.isEmpty()) grantGuard.requireAddMembers(List.of(employeeId), added);
        if (!removed.isEmpty()) grantGuard.requireAction(RoleGrantGuard.REMOVE_MEMBER);
        for (Long roleId : removed) memberships.deleteByEmployeeIdRoleId(employeeId, roleId);
        if (!added.isEmpty()) insert(employeeId, added);
    }

    private void insert(Long employeeId, Set<Long> roleIds) {
        writes.saveBatch(roleIds.stream().map(id -> new RoleEmployeeEntity(id, employeeId)).toList());
    }
}
