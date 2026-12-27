package org.openats.modules.organization.department.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.organization.department.entity.DepartmentEntity;
import org.openats.modules.organization.department.vo.DepartmentVO;

/**
 * 部门
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Mapper
public interface DepartmentMapper extends BaseMapper<DepartmentEntity> {
    @org.apache.ibatis.annotations.Select("SELECT department_name FROM t_department WHERE department_id=#{id} FOR UPDATE")
    String lockName(@org.apache.ibatis.annotations.Param("id") Long id);


    /**
     * 根据部门id，查询此部门直接子部门的数量
     *
     */
    Integer countSubDepartment(@Param("departmentId") Long departmentId);

    /**
     * 获取全部部门列表
     */
    List<DepartmentVO> listAll();

    DepartmentVO selectDepartmentVO(@Param("departmentId")Long departmentId);
}
