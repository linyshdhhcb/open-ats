package org.openats.modules.permission.scope.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import java.util.List;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.modules.permission.scope.service.DataScopeService;
import org.openats.modules.permission.scope.vo.DataScopeOptionsVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 查询支持的数据范围类型
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_DATA_SCOPE)
public class DataScopeController {

    @Resource
    private DataScopeService dataScopeService;

    @Operation(summary = "获取当前系统所配置的所有数据范围 ")
    @GetMapping("/dataScope/list")
    @PreAuthorize("@permission.has('system:role:dataScope:query')")
    public ApiResponse<List<DataScopeOptionsVO>> dataScopeList() {
        return dataScopeService.dataScopeList();
    }

}
