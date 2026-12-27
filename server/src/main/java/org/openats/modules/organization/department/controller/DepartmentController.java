package org.openats.modules.organization.department.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.modules.organization.department.dto.DepartmentCreateDTO;
import org.openats.modules.organization.department.dto.DepartmentUpdateDTO;
import org.openats.modules.organization.department.service.DepartmentService;
import org.openats.modules.organization.department.vo.DepartmentTreeVO;
import org.openats.modules.organization.department.vo.DepartmentVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 部门
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_DEPARTMENT)
public class DepartmentController {

    @Resource
    private DepartmentService departmentService;

    @Operation(summary = "查询部门树形列表 ")
    @GetMapping("/department/treeList")
    public ApiResponse<List<DepartmentTreeVO>> departmentTree() {
        return departmentService.departmentTree();
    }

    @Operation(summary = "添加部门 ")
    @PostMapping("/department/add")
    @PreAuthorize("@permission.has('system:department:add')")
    public ApiResponse<String> addDepartment(@Valid @RequestBody DepartmentCreateDTO createDTO) {
        return departmentService.addDepartment(createDTO);
    }

    @Operation(summary = "更新部门 ")
    @PostMapping("/department/update")
    @PreAuthorize("@permission.has('system:department:update')")
    public ApiResponse<String> updateDepartment(@Valid @RequestBody DepartmentUpdateDTO updateDTO) {
        return departmentService.updateDepartment(updateDTO);
    }

    @Operation(summary = "删除部门 ")
    @GetMapping("/department/delete/{departmentId}")
    @PreAuthorize("@permission.has('system:department:delete')")
    public ApiResponse<String> deleteDepartment(@PathVariable Long departmentId) {
        return departmentService.deleteDepartment(departmentId);
    }

    @Operation(summary = "查询部门列表 ")
    @GetMapping("/department/listAll")
    public ApiResponse<List<DepartmentVO>> listAll() {
        return ApiResponse.ok(departmentService.listAll());
    }

}
