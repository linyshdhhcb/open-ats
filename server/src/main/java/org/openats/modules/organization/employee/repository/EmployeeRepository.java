package org.openats.modules.organization.employee.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import java.util.List;
import org.openats.modules.organization.api.EmployeeRoles;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 员工与角色关联的事务写入
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class EmployeeRepository extends ServiceImpl<EmployeeMapper, EmployeeEntity> {

    @Resource
    private EmployeeMapper employeeMapper;

    @Resource
    private EmployeeRoles employeeRoles;

    @Transactional(rollbackFor = Throwable.class)
    public void saveEmployee(EmployeeEntity employee, List<Long> roleIds) {
        employeeMapper.insert(employee);
        employeeRoles.assign(employee.getEmployeeId(), roleIds);
    }

    @Transactional(rollbackFor = Throwable.class)
    public void updateEmployee(EmployeeEntity employee, List<Long> roleIds) {
        employeeMapper.updateById(employee);
        employeeRoles.replace(employee.getEmployeeId(), roleIds);
    }
}
