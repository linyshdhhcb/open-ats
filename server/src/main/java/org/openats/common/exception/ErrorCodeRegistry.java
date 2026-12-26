package org.openats.common.exception;

import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UnexpectedErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;

import static org.openats.common.exception.ErrorCodeRangeContainer.register;

/**
 * 注册code状态码 <br>
 * ps：为什么要在此处不那么优雅的手动注册？
 * 主要是为了能统一、清晰、浏览当前定义的所有状态码
 * 方便后续维护
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
public class ErrorCodeRegistry {

    static {

        // 系统 错误码
        register(SystemErrorCodeEnum.class, 10001, 20000);

        // 意外 错误码
        register(UnexpectedErrorCodeEnum.class, 20001, 30000);

        // 用户 通用错误码
        register(UserErrorCodeEnum.class, 30001, 40000);

    }

    public static int initialize() {
        return ErrorCodeRangeContainer.initialize();
    }

}
