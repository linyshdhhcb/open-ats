package org.openats.modules.system.config.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.system.config.service.ConfigService;
import org.openats.modules.system.config.vo.ConfigVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
public class ConfigController extends SupportController {

    @Resource
    private ConfigService configService;

    @Operation(summary = "查询配置详情 ")
    @GetMapping("/config/queryByKey")
    @PreAuthorize("@permission.has('support:config:query')")
    public ApiResponse<ConfigVO> queryByKey(@RequestParam String configKey) {
        return configService.queryByKey(configKey);
    }

}
