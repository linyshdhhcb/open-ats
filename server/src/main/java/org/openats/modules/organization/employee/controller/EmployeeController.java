package org.openats.modules.organization.employee.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.security.encryption.annotation.ApiDecrypt;
import org.openats.modules.organization.employee.dto.EmployeeAvatarUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeCreateDTO;
import org.openats.modules.organization.employee.dto.EmployeeDepartmentBatchUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeePasswordUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeProfileUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeQueryDTO;
import org.openats.modules.organization.employee.dto.EmployeeUpdateDTO;
import org.openats.modules.organization.employee.service.EmployeeService;
import org.openats.modules.organization.employee.vo.EmployeeVO;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 员工
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_EMPLOYEE)
public class EmployeeController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private EmployeeService employeeService;

    @Resource
    private SecurityPolicy securityPolicy;

    @PostMapping("/employee/query")
    @Operation(summary = "员工管理查询 ")
    public ApiResponse<PageResult<EmployeeVO>> query(@Valid @RequestBody EmployeeQueryDTO query) {
        return employeeService.queryEmployee(query);
    }

    @Operation(summary = "添加员工(返回添加员工的密码) ")
    @PostMapping("/employee/add")
    @PreAuthorize("@permission.has('system:employee:add')")
    public ApiResponse<String> addEmployee(@Valid @RequestBody EmployeeCreateDTO employeeAddForm) {
        return employeeService.addEmployee(employeeAddForm);
    }

    @Operation(summary = "更新员工 ")
    @PostMapping("/employee/update")
    @PreAuthorize("@permission.has('system:employee:update')")
    public ApiResponse<String> updateEmployee(@Valid @RequestBody EmployeeUpdateDTO employeeUpdateForm) {
        return employeeService.updateEmployee(employeeUpdateForm);
    }

    @Operation(summary = "更新员工个人中心信息 ")
    @PostMapping("/employee/update/center")
    public ApiResponse<String> updateCenter(@Valid @RequestBody EmployeeProfileUpdateDTO updateCenterForm) {
        updateCenterForm.setEmployeeId(identity.currentStaffId());
        return employeeService.updateCenter(updateCenterForm);
    }

    @Operation(summary = "更新登录人头像 ")
    @PostMapping("/employee/update/avatar")
    public ApiResponse<String> updateAvatar(@Valid @RequestBody EmployeeAvatarUpdateDTO employeeUpdateAvatarForm) {
        employeeUpdateAvatarForm.setEmployeeId(identity.currentStaffId());
        return employeeService.updateAvatar(employeeUpdateAvatarForm);
    }

    @Operation(summary = "更新员工禁用/启用状态 ")
    @GetMapping("/employee/update/disabled/{employeeId}")
    @PreAuthorize("@permission.has('system:employee:disabled')")
    public ApiResponse<String> updateDisableFlag(@PathVariable Long employeeId) {
        return employeeService.updateDisableFlag(employeeId);
    }

    @Operation(summary = "批量删除员工 ")
    @PostMapping("/employee/update/batch/delete")
    @PreAuthorize("@permission.has('system:employee:delete')")
    public ApiResponse<String> batchUpdateDeleteFlag(@RequestBody List<Long> employeeIdList) {
        return employeeService.batchUpdateDeleteFlag(employeeIdList);
    }

    @Operation(summary = "批量调整员工部门 ")
    @PostMapping("/employee/update/batch/department")
    @PreAuthorize("@permission.has('system:employee:department:update')")
    public ApiResponse<String> batchUpdateDepartment(@Valid @RequestBody EmployeeDepartmentBatchUpdateDTO batchUpdateDepartmentForm) {
        return employeeService.batchUpdateDepartment(batchUpdateDepartmentForm);
    }

    @Operation(summary = "修改密码 ")
    @PostMapping("/employee/update/password")
    @ApiDecrypt
    public ApiResponse<String> updatePassword(@Valid @RequestBody EmployeePasswordUpdateDTO updatePasswordForm) {
        var actor = identity.currentStaff();
        updatePasswordForm.setEmployeeId(actor == null ? null : actor.getUserId());
        return employeeService.updatePassword(actor, updatePasswordForm);
    }

    @Operation(summary = "获取密码复杂度 ")
    @GetMapping("/employee/getPasswordComplexityEnabled")
    @ApiDecrypt
    public ApiResponse<Boolean> getPasswordComplexityEnabled() {
        return ApiResponse.ok(securityPolicy.isPasswordComplexityEnabled());
    }

    @Operation(summary = "重置员工密码 ")
    @GetMapping("/employee/update/password/reset/{employeeId}")
    @PreAuthorize("@permission.has('system:employee:password:reset')")
    public ApiResponse<String> resetPassword(@PathVariable Long employeeId) {
        return employeeService.resetPassword(employeeId);
    }

    @Operation(summary = "查询员工-根据部门id ")
    @GetMapping("/employee/getAllEmployeeByDepartmentId/{departmentId}")
    public ApiResponse<List<EmployeeVO>> getAllEmployeeByDepartmentId(@PathVariable Long departmentId) {
        return employeeService.getAllEmployeeByDepartmentId(departmentId);
    }

    @Operation(summary = "查询所有员工 ")
    @GetMapping("/employee/queryAll")
    public ApiResponse<List<EmployeeVO>> queryAllEmployee(@RequestParam(value = "disabledFlag", required = false) Boolean disabledFlag) {
        return employeeService.queryAllEmployee(disabledFlag);
    }

}
