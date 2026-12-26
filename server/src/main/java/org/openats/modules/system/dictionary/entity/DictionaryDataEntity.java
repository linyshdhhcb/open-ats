package org.openats.modules.system.dictionary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 字典数据表 实体类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
@TableName("t_dict_data")
public class DictionaryDataEntity {

    /**
     * 字典数据id
     */
    @TableId(type = IdType.AUTO)
    private Long dictDataId;

    /**
     * 字典id
     */
    private Long dictId;

    /**
     * 字典项值
     */
    private String dataValue;

    /**
     * 字典项显示名称
     */
    private String dataLabel;

    /**
     * 字典项样式
     */
    private String dataStyle;

    /**
     * 备注
     */
    private String remark;

    /**
     * 排序（越大越靠前）
     */
    private Integer sortOrder;

    /**
     * 禁用状态
     */
    private Boolean disabledFlag;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

}
