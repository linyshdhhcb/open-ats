package org.openats.modules.system.config.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openats.common.enums.BaseEnum;

/**
 * 系统配置常量类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Getter
@AllArgsConstructor
public enum ConfigKeyEnum implements BaseEnum {

    LEVEL3_PROTECT_CONFIG("level3_protect_config", "三级等保配置"),
    ;

    private final String value;

    private final String desc;
}
