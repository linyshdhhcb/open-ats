package org.openats.modules.system.dictionary.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.validation.ValidateList;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.system.dictionary.dto.DictionaryCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataUpdateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryQueryDTO;
import org.openats.modules.system.dictionary.dto.DictionaryUpdateDTO;
import org.openats.modules.system.dictionary.service.DictionaryService;
import org.openats.modules.system.dictionary.vo.DictionaryDataVO;
import org.openats.modules.system.dictionary.vo.DictionaryVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 数据字典 Controller
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Tag(name = ApiTagConstants.Support.DICT)
@RestController
public class DictionaryController extends SupportController {

    @Resource
    private DictionaryService dictService;

    // -------------------  获取全部数据 -------------------

    @Operation(summary = "获取全部数据（供前端缓存使用） ")
    @GetMapping("/dict/getAllDictData")
    public ApiResponse<List<DictionaryDataVO>> getAll() {
        return ApiResponse.ok(dictService.getAll());
    }

    @Operation(summary = "获取所有字典code ")
    @GetMapping("/dict/getAllDict")
    public ApiResponse<List<DictionaryVO>> getAllDict() {
        return ApiResponse.ok(dictService.getAllDict());
    }

    // -------------------  字典 -------------------

    @Operation(summary = "分页查询 ")
    @PostMapping("/dict/queryPage")
    @PreAuthorize("@permission.has('support:dict:query')")
    public ApiResponse<PageResult<DictionaryVO>> queryPage(@RequestBody @Valid DictionaryQueryDTO queryForm) {
        return ApiResponse.ok(dictService.queryPage(queryForm));
    }

    @Operation(summary = "添加 ")
    @PostMapping("/dict/add")
    @PreAuthorize("@permission.has('support:dict:add')")
    public ApiResponse<String> add(@RequestBody @Valid DictionaryCreateDTO addForm) {
        return dictService.add(addForm);
    }

    @Operation(summary = "更新 ")
    @PostMapping("/dict/update")
    @PreAuthorize("@permission.has('support:dict:update')")
    public ApiResponse<String> update(@RequestBody @Valid DictionaryUpdateDTO updateForm) {
        return dictService.update(updateForm);
    }

    @Operation(summary = "启用/禁用 ")
    @GetMapping("/dict/updateDisabled/{dictId}")
    @PreAuthorize("@permission.has('support:dict:updateDisabled')")
    public ApiResponse<String> updateDisabled(@PathVariable Long dictId) {
        return dictService.updateDisabled(dictId);
    }

    @Operation(summary = "批量删除 ")
    @PostMapping("/dict/batchDelete")
    @PreAuthorize("@permission.has('support:dict:delete')")
    public ApiResponse<String> batchDelete(@RequestBody ValidateList<Long> idList) {
        return dictService.batchDelete(idList);
    }

    @Operation(summary = "单个删除 ")
    @GetMapping("/dict/delete/{dictId}")
    @PreAuthorize("@permission.has('support:dict:delete')")
    public ApiResponse<String> delete(@PathVariable Long dictId) {
        return dictService.delete(dictId);
    }

    // -------------------  字典数据 -------------------

    @Operation(summary = "字典数据 分页查询 ")
    @GetMapping("/dict/dictData/queryDictData/{dictId}")
    @PreAuthorize("@permission.has('support:dictData:query')")
    public ApiResponse<List<DictionaryDataVO>> queryDictData(@PathVariable Long dictId) {
        return ApiResponse.ok(dictService.queryDictData(dictId));
    }

    @Operation(summary = "字典数据 启用/禁用 ")
    @GetMapping("/dict/dictData/updateDisabled/{dictDataId}")
    @PreAuthorize("@permission.has('support:dictData:updateDisabled')")
    public ApiResponse<String> updateDictDataDisabled(@PathVariable Long dictDataId) {
        return dictService.updateDictDataDisabled(dictDataId);
    }

    @Operation(summary = "字典数据 添加 ")
    @PostMapping("/dict/dictData/add")
    @PreAuthorize("@permission.has('support:dictData:add')")
    public ApiResponse<String> addDictData(@RequestBody @Valid DictionaryDataCreateDTO addForm) {
        return dictService.addDictData(addForm);
    }

    @Operation(summary = "字典数据 更新 ")
    @PostMapping("/dict/dictData/update")
    @PreAuthorize("@permission.has('support:dictData:update')")
    public ApiResponse<String> updateDictData(@RequestBody @Valid DictionaryDataUpdateDTO updateForm) {
        return dictService.updateDictData(updateForm);
    }

    @Operation(summary = "字典数据 批量删除 ")
    @PostMapping("/dict/dictData/batchDelete")
    @PreAuthorize("@permission.has('support:dictData:delete')")
    public ApiResponse<String> batchDeleteDictData(@RequestBody ValidateList<Long> idList) {
        return dictService.batchDeleteDictData(idList);
    }

    @Operation(summary = "字典数据 单个删除 ")
    @GetMapping("/dict/dictData/delete/{dictDataId}")
    @PreAuthorize("@permission.has('support:dictData:delete')")
    public ApiResponse<String> deleteDictData(@PathVariable Long dictDataId) {
        return dictService.deleteDictData(dictDataId);
    }

}
