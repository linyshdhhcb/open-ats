package org.openats.modules.permission.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "关键字")
    private String keywords;

    @Schema(description = "角色id")
    private String roleId;
}
