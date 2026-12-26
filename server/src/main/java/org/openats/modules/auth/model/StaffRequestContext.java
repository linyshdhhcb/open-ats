package org.openats.modules.auth.model;

import org.openats.common.model.RequestContext;
import org.openats.common.model.RequestUser;
import org.openats.modules.auth.login.model.SessionEmployee;

/**
 * admin 端的请求工具类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
public final class StaffRequestContext {

    public static SessionEmployee getRequestUser() {
        return (SessionEmployee) RequestContext.getRequestUser();
    }

    public static Long getRequestUserId() {
        RequestUser requestUser = getRequestUser();
        return null == requestUser ? null : requestUser.getUserId();
    }

}
