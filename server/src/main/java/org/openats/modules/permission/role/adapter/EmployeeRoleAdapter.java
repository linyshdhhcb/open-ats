package org.openats.modules.permission.role.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.modules.organization.api.EmployeeRoles;
import org.openats.modules.permission.role.entity.RoleEmployeeEntity;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.service.RoleEmployeeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeRoleAdapter implements EmployeeRoles {
    private final RoleEmployeeMapper memberships;
    private final RoleEmployeeService roles;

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
        if (roleIds == null || roleIds.isEmpty()) return;
        roles.batchInsert(roleIds.stream().map(id -> new RoleEmployeeEntity(id, employeeId)).toList());
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void replace(Long employeeId, List<Long> roleIds) {
        memberships.deleteByEmployeeId(employeeId);
        assign(employeeId, roleIds);
    }
}
