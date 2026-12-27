package org.openats.modules.permission.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Set;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 角色的员工查询
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class RoleEmployeeQueryDTO extends PageQueryDTO {

    private static final Set<String> SORTABLE_COLUMNS = columnsOf("t_employee",
            "employee_id", "login_name", "actual_name", "phone", "department_id",
            "disabled_flag", "create_time");

    @Override
    public Set<String> sortableColumns() {
        return Boolean.TRUE.equals(residual) ? Set.of("employee_id", "t_role_employee.employee_id") : SORTABLE_COLUMNS;
    }

    @Schema(description = "关键字")
    private String keywords;

    @Schema(description = "角色id")
    @NotBlank(message = "角色id不能为空")
    @Pattern(regexp = "[1-9][0-9]{0,18}", message = "角色id必须为正整数")
    @DecimalMax(value = "9223372036854775807", message = "角色id超出范围")
    private String roleId;

    @Schema(description = "仅查询已删除或不存在的员工关联，只返回员工 ID")
    private Boolean residual;
}
