package org.openats.modules.organization.department.service;

import jakarta.annotation.Resource;
import java.util.List;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.organization.department.cache.DepartmentCache;
import org.openats.modules.organization.department.dto.DepartmentCreateDTO;
import org.openats.modules.organization.department.dto.DepartmentUpdateDTO;
import org.openats.modules.organization.department.entity.DepartmentEntity;
import org.openats.modules.organization.department.mapper.DepartmentMapper;
import org.openats.modules.organization.department.vo.DepartmentTreeVO;
import org.openats.modules.organization.department.vo.DepartmentVO;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;

/**
 * 部门 service
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class DepartmentService {

    @Resource
    private DepartmentMapper departmentMapper;

    @Resource
    private EmployeeMapper employeeMapper;

    @Resource
    private DepartmentCache departmentCache;

    // ---------------------------- 增加、修改、删除 ----------------------------

    /**
     * 新增添加部门
     */

    public ApiResponse<String> addDepartment(DepartmentCreateDTO departmentAddForm) {
        DepartmentEntity departmentEntity = BeanCopyUtils.copy(departmentAddForm, DepartmentEntity.class);
        departmentMapper.insert(departmentEntity);
        this.clearCache();
        return ApiResponse.ok();
    }

    /**
     * 更新部门信息
     */
    public ApiResponse<String> updateDepartment(DepartmentUpdateDTO updateDTO) {
        if (updateDTO.getParentId() == null) {
            return ApiResponse.userErrorParam("父级部门id不能为空");
        }
        DepartmentEntity entity = departmentMapper.selectById(updateDTO.getDepartmentId());
        if (entity == null) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        DepartmentEntity departmentEntity = BeanCopyUtils.copy(updateDTO, DepartmentEntity.class);
        departmentEntity.setSort(updateDTO.getSort());
        departmentMapper.updateById(departmentEntity);
        this.clearCache();
        return ApiResponse.ok();
    }

    /**
     * 根据id删除部门
     * 1、需要判断当前部门是否有子部门,有子部门则不允许删除
     * 2、需要判断当前部门是否有员工，有员工则不能删除
     */
    public ApiResponse<String> deleteDepartment(Long departmentId) {
        DepartmentEntity departmentEntity = departmentMapper.selectById(departmentId);
        if (null == departmentEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        // 是否有子级部门
        int subDepartmentNum = departmentMapper.countSubDepartment(departmentId);
        if (subDepartmentNum > 0) {
            return ApiResponse.userErrorParam("请先删除子级部门");
        }

        // 是否有未删除员工
        int employeeNum = employeeMapper.countByDepartmentId(departmentId, Boolean.FALSE);
        if (employeeNum > 0) {
            return ApiResponse.userErrorParam("请先删除部门员工");
        }
        departmentMapper.deleteById(departmentId);
        // 清除缓存
        this.clearCache();
        return ApiResponse.ok();
    }

    /**
     * 清除自身以及下级的id列表缓存
     */
    private void clearCache() {
        departmentCache.clearCache();
    }

    // ---------------------------- 查询 ----------------------------

    /**
     * 获取部门树形结构
     */
    public ApiResponse<List<DepartmentTreeVO>> departmentTree() {
        List<DepartmentTreeVO> treeVOList = departmentCache.getDepartmentTree();
        return ApiResponse.ok(treeVOList);
    }

    /**
     * 自身以及所有下级的部门id列表
     */
    public List<Long> selfAndChildrenIdList(Long departmentId) {
        return departmentCache.getDepartmentSelfAndChildren(departmentId);
    }

    /**
     * 获取所有部门
     */
    public List<DepartmentVO> listAll() {
        return departmentCache.getDepartmentList();
    }

    /**
     * 获取部门
     */
    public DepartmentVO getDepartmentById(Long departmentId) {
        return departmentMapper.selectDepartmentVO(departmentId);
    }

    /**
     * 获取部门路径：/公司/研发部/产品组
     */
    public String getDepartmentPath(Long departmentId) {
        return departmentCache.getDepartmentPathMap().get(departmentId);
    }

}
