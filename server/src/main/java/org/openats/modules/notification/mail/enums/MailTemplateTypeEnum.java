package org.openats.modules.notification.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openats.common.enums.BaseEnum;

/**
 * 邮件模板类型
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Getter
@AllArgsConstructor
public enum MailTemplateTypeEnum implements BaseEnum {

    STRING("string", "字符串替代器"),

    FREEMARKER("freemarker", "freemarker模板引擎");

    private String value;

    private String desc;

}