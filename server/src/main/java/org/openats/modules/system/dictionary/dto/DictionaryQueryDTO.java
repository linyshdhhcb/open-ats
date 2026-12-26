package org.openats.modules.system.dictionary.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.openats.common.model.PageQueryDTO;

/**
 * 数据字典 分页查询表单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
@EqualsAndHashCode(callSuper = false)
public class DictionaryQueryDTO extends PageQueryDTO {

    @Schema(description = "关键字")
    private String keywords;

    @Schema(description = "禁用状态")
    private Boolean disabledFlag;

}
