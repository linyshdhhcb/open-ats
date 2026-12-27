package org.openats.modules.organization.position.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.validation.ValidateList;
import org.openats.modules.organization.position.dto.PositionCreateDTO;
import org.openats.modules.organization.position.dto.PositionQueryDTO;
import org.openats.modules.organization.position.dto.PositionUpdateDTO;
import org.openats.modules.organization.position.service.PositionService;
import org.openats.modules.organization.position.vo.PositionVO;
import org.springframework.web.bind.annotation.*;

/**
 * 职务表 Controller
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@RestController
@Tag(name = SystemApiTagConstants.System.SYSTEM_POSITION)
public class PositionController {

    @Resource
    private PositionService positionService;

    @Operation(summary = "分页查询 ")
    @AdministratorOnly
    @PostMapping("/position/queryPage")
    public ApiResponse<PageResult<PositionVO>> queryPage(@RequestBody @Valid PositionQueryDTO queryForm) {
        return ApiResponse.ok(positionService.queryPage(queryForm));
    }

    @Operation(summary = "添加 ")
    @AdministratorOnly
    @PostMapping("/position/add")
    public ApiResponse<String> add(@RequestBody @Valid PositionCreateDTO addForm) {
        return positionService.add(addForm);
    }

    @Operation(summary = "更新 ")
    @AdministratorOnly
    @PostMapping("/position/update")
    public ApiResponse<String> update(@RequestBody @Valid PositionUpdateDTO updateForm) {
        return positionService.update(updateForm);
    }

    @Operation(summary = "批量删除 ")
    @AdministratorOnly
    @PostMapping("/position/batchDelete")
    public ApiResponse<String> batchDelete(@RequestBody ValidateList<Long> idList) {
        return positionService.batchDelete(idList);
    }

    @Operation(summary = "单个删除 ")
    @AdministratorOnly
    @GetMapping("/position/delete/{positionId}")
    public ApiResponse<String> batchDelete(@PathVariable Long positionId) {
        return positionService.delete(positionId);
    }

    @Operation(summary = "不分页查询 ")
    @GetMapping("/position/queryList")
    public ApiResponse<List<PositionVO>> queryList() {
        return ApiResponse.ok(positionService.queryList());
    }
}
