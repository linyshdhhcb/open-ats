package org.openats.modules.permission.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 角色 查询
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class RoleQueryDTO extends PageQueryDTO {

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "角色id")
    private String roleId;
}
