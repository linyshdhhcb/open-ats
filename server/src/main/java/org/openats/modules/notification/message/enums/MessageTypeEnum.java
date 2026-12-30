package org.openats.modules.notification.message.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openats.common.enums.BaseEnum;

/**
 * 消息类型
 *
 * 
 * @date 2024/06/22 20:20
 */
@Getter
@AllArgsConstructor
public enum MessageTypeEnum implements BaseEnum {

    MAIL(1, "站内信");

    private final Integer value;

    private final String desc;
}
