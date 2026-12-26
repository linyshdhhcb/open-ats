package org.openats.modules.permission.role.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.openats.modules.permission.role.entity.RoleEmployeeEntity;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.springframework.stereotype.Service;

/**
 * 角色与员工关联持久化
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class RoleEmployeeRepository extends ServiceImpl<RoleEmployeeMapper, RoleEmployeeEntity> {

}
