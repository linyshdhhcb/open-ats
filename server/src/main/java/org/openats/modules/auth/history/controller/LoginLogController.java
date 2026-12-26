package org.openats.modules.auth.history.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.model.RequestContext;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.auth.history.dto.LoginLogQueryDTO;
import org.openats.modules.auth.history.service.LoginLogService;
import org.openats.modules.auth.history.vo.LoginLogVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = ApiTagConstants.Support.LOGIN_LOG)
public class LoginLogController extends SupportController {

    @Resource
    private LoginLogService loginLogService;

    @Operation(summary = "分页查询 ")
    @PostMapping("/loginLog/page/query")
    @SaCheckPermission("support:loginLog:query")
    public ApiResponse<PageResult<LoginLogVO>> queryByPage(@RequestBody LoginLogQueryDTO queryForm) {
        return loginLogService.queryByPage(queryForm);
    }

    @Operation(summary = "分页查询当前登录人信息")
    @PostMapping("/loginLog/page/query/login")
    public ApiResponse<PageResult<LoginLogVO>> queryByPageLogin(@RequestBody LoginLogQueryDTO queryForm) {
        RequestUser requestUser = RequestContext.getRequestUser();
        queryForm.setUserId(requestUser.getUserId());
        queryForm.setUserType(requestUser.getUserType().getValue());
        return loginLogService.queryByPage(queryForm);
    }

}
