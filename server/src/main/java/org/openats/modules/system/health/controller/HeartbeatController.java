package org.openats.modules.system.health.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.system.health.dto.HeartbeatRecordQueryDTO;
import org.openats.modules.system.health.service.HeartbeatService;
import org.openats.modules.system.health.vo.HeartbeatRecordVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 心跳记录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Tag(name = ApiTagConstants.Support.HEART_BEAT)
@AdministratorOnly
@RestController
public class HeartbeatController extends SupportController {

    @Resource
    private HeartbeatService heartBeatService;

    @PostMapping("/heartBeat/query")
    @Operation(summary = "查询心跳记录 ")
    public ApiResponse<PageResult<HeartbeatRecordVO>> query(@RequestBody @Valid HeartbeatRecordQueryDTO pageParam) {
        return heartBeatService.pageQuery(pageParam);
    }

}
