package org.openats.modules.audit.operation.annotation;

import java.lang.annotation.*;

/**
 * 用户操作日志 注解
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Documented
public @interface OperateLog {

}
