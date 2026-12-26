package org.openats.modules.organization.position.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 职务表 分页查询表单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
public class PositionQueryDTO extends PageQueryDTO{

    @Schema(description = "关键字查询")
    private String keywords;

    @Schema(hidden = true)
    private Boolean deletedFlag;
}