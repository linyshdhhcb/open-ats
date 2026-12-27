package org.openats.modules.permission.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
        return SORTABLE_COLUMNS;
    }

    @Schema(description = "关键字")
    private String keywords;

    @Schema(description = "角色id")
    private String roleId;
}
