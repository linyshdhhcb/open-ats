package org.openats.modules.organization.employee.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.organization.department.entity.DepartmentEntity;
import org.openats.modules.organization.department.mapper.DepartmentMapper;
import org.openats.modules.organization.department.service.DepartmentService;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeDirectoryService implements EmployeeDirectory {
    private final EmployeeMapper employees;
    private final DepartmentService departments;
    private final DepartmentMapper departmentMapper;

    @Override
    public Map<Long, EmployeeProfile> membershipProfiles(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return employees.membershipProfiles(ids).stream()
                .collect(Collectors.toMap(EmployeeProfile::getEmployeeId, employee -> employee));
    }

    @Override
    public EmployeeProfile findById(Long id) {
        return employees.selectProfileById(id);
    }

    @Override
    public EmployeeProfile findByLoginName(String name) {
        return employees.selectProfileByLoginName(name);
    }

    @Override
    public String departmentName(Long id) {
        var department = departments.getDepartmentById(id);
        return department == null ? null : department.getDepartmentName();
    }

    @Override
    public Map<Long, String> departmentNames(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return departmentMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(DepartmentEntity::getDepartmentId, DepartmentEntity::getDepartmentName));
    }

    @Override
    public List<Long> departmentTree(Long id) {
        return departments.selfAndChildrenIdList(id);
    }

    @Override
    public List<Long> employeeIds(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return ids.size() == 1 ? employees.getEmployeeIdByDepartmentId(ids.get(0), false)
                : employees.getEmployeeIdByDepartmentIdList(ids, false);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Set<Long> lockActiveEmployeeIds(Collection<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        return employees.lockActiveEmployeeIds(ids);
    }

    @Override
    public String lockDepartmentName(Long id) {
        return departmentMapper.lockName(id);
    }
}
