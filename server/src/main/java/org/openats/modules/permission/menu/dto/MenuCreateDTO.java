package org.openats.modules.permission.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 菜单 添加表单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class MenuCreateDTO extends MenuDTO {

    @Schema(hidden = true)
    private Long createUserId;
}
