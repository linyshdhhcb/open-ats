package org.openats.modules.system.dictionary.enums;

import lombok.Getter;
import org.openats.common.enums.BaseEnum;

/**
 * 字典回显样式 枚举
 */
@Getter
public enum DictionaryDataStyleEnum implements BaseEnum {

    DEFAULT("默认", "default"),
    PRIMARY("主要", "primary"),
    SUCCESS("成功", "success"),
    INFO("信息", "info"),
    WARNING("警告", "warning"),
    DANGER("危险", "danger");

    private final String value;

    private final String desc;

    DictionaryDataStyleEnum(String desc, String value) {
        this.desc = desc;
        this.value = value;
    }
}
