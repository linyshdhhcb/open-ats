package org.openats.modules.system.dictionary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 字典数据表 列表VO
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
public class DictionaryDataVO implements Serializable {

    @Schema(description = "字典数据id")
    private Long dictDataId;

    @Schema(description = "字典id")
    private Long dictId;

    @Schema(description = "字典编码")
    private String dictCode;

    @Schema(description = "字典名字")
    private String dictName;

    @Schema(description = "字典禁用状态")
    private Boolean dictDisabledFlag;

    @Schema(description = "字典项值")
    private String dataValue;

    @Schema(description = "字典项显示名称")
    private String dataLabel;

    @Schema(description = "字典项回显")
    private String dataStyle;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "排序（越大越靠前）")
    private Integer sortOrder;

    @Schema(description = "禁用状态")
    private Boolean disabledFlag;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
