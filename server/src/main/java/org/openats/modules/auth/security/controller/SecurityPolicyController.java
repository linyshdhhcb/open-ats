package org.openats.modules.auth.security.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.validation.ValidateList;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.auth.security.dto.LoginFailQueryDTO;
import org.openats.modules.auth.security.service.LoginAttemptService;
import org.openats.modules.auth.security.vo.LoginFailVO;
import org.openats.modules.system.api.SecurityPolicy;
import org.openats.modules.system.api.SecurityPolicyDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 网络安全
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@AdministratorOnly
@RestController
@Tag(name = ApiTagConstants.Support.PROTECT)
public class SecurityPolicyController extends SupportController {

    @Resource
    private LoginAttemptService loginAttemptService;

    @Resource
    private SecurityPolicy securityPolicy;

    @Operation(summary = "分页查询 ")
    @PostMapping("/protect/loginFail/queryPage")
    public ApiResponse<PageResult<LoginFailVO>> queryPage(@RequestBody @Valid LoginFailQueryDTO queryForm) {
        return ApiResponse.ok(loginAttemptService.queryPage(queryForm));
    }

    @Operation(summary = "批量删除 ")
    @PostMapping("/protect/loginFail/batchDelete")
    public ApiResponse<String> batchDelete(@RequestBody ValidateList<Long> idList) {
        return loginAttemptService.batchDelete(idList);
    }

    @Operation(summary = "更新三级等保配置 ")
    @PostMapping("/protect/level3protect/updateConfig")
    public ApiResponse<String> updateConfig(@RequestBody @Valid SecurityPolicyDTO configForm) {
        return securityPolicy.updateSecurityPolicy(configForm);
    }

    @Operation(summary = "查询 三级等保配置 ")
    @GetMapping("/protect/level3protect/getConfig")
    public ApiResponse<String> getConfig() {
        return ApiResponse.ok(securityPolicy.currentConfiguration());
    }
}
