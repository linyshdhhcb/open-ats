package org.openats.modules.system.table.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.duplicate.annotation.RepeatSubmit;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.system.table.dto.TableColumnUpdateDTO;
import org.openats.modules.system.table.service.TableColumnService;
import org.springframework.web.bind.annotation.*;

/**
 * 表格自定义列（前端用户自定义表格列，并保存到数据库里）
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@RestController
@Tag(name = ApiTagConstants.Support.TABLE_COLUMN)
public class TableColumnController extends SupportController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private TableColumnService tableColumnService;

    @Operation(summary = "修改表格列 ")
    @PostMapping("/tableColumn/update")
    @RepeatSubmit
    public ApiResponse<String> updateTableColumn(@RequestBody @Valid TableColumnUpdateDTO updateForm) {
        return tableColumnService.updateTableColumns(identity.currentStaff(), updateForm);
    }

    @Operation(summary = "恢复默认（删除） ")
    @GetMapping("/tableColumn/delete/{tableId}")
    @RepeatSubmit
    public ApiResponse<String> deleteTableColumn(@PathVariable Integer tableId) {
        return tableColumnService.deleteTableColumn(identity.currentStaff(), tableId);
    }

    @Operation(summary = "查询表格列 ")
    @GetMapping("/tableColumn/getColumns/{tableId}")
    public ApiResponse<String> getColumns(@PathVariable Integer tableId) {
        return ApiResponse.ok(tableColumnService.getTableColumns(identity.currentStaff(), tableId));
    }
}
