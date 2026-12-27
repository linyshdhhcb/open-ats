package org.openats.modules.system.config.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.system.config.dto.ConfigCreateDTO;
import org.openats.modules.system.config.dto.ConfigQueryDTO;
import org.openats.modules.system.config.dto.ConfigUpdateDTO;
import org.openats.modules.system.config.service.ConfigService;
import org.openats.modules.system.config.vo.ConfigVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Tag(name = ApiTagConstants.Support.CONFIG)
@RestController
public class SettingsAdminController extends SupportController {

    @Resource
    private ConfigService configService;

    @Operation(summary = "分页查询系统配置 ")
    @PostMapping("/config/query")
    @PreAuthorize("@permission.has('support:config:query')")
    public ApiResponse<PageResult<ConfigVO>> queryConfigPage(@RequestBody @Valid ConfigQueryDTO queryForm) {
        return configService.queryConfigPage(queryForm);
    }

    @Operation(summary = "添加配置参数 ")
    @PostMapping("/config/add")
    @PreAuthorize("@permission.has('support:config:add')")
    public ApiResponse<String> addConfig(@RequestBody @Valid ConfigCreateDTO configAddForm) {
        return configService.add(configAddForm);
    }

    @Operation(summary = "修改配置参数 ")
    @PostMapping("/config/update")
    @PreAuthorize("@permission.has('support:config:update')")
    public ApiResponse<String> updateConfig(@RequestBody @Valid ConfigUpdateDTO updateForm) {
        return configService.updateConfig(updateForm);
    }

}
