package org.openats.modules.system.table.service;

import com.alibaba.fastjson.JSONArray;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.modules.system.table.dto.TableColumnUpdateDTO;
import org.openats.modules.system.table.entity.TableColumnEntity;
import org.openats.modules.system.table.mapper.TableColumnMapper;
import org.springframework.stereotype.Service;

/**
 * 表格自定义列（前端用户自定义表格列，并保存到数据库里）
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class TableColumnService {

    @Resource
    private TableColumnMapper tableColumnMapper;

    /**
     * 获取 - 表格列
     *
     * @return
     */
    public String getTableColumns(RequestUser requestUser, Integer tableId) {
        TableColumnEntity tableColumnEntity = tableColumnMapper.selectByUserIdAndTableId(requestUser.getUserId(), requestUser.getUserType().getValue(), tableId);
        return tableColumnEntity == null ? null : tableColumnEntity.getColumns();
    }

    /**
     * 更新表格列
     *
     * @return
     */
    public ApiResponse<String> updateTableColumns(RequestUser requestUser, TableColumnUpdateDTO updateForm) {
        if (CollectionUtils.isEmpty(updateForm.getColumnList())) {
            return ApiResponse.ok();
        }
        Integer tableId = updateForm.getTableId();
        TableColumnEntity tableColumnEntity = tableColumnMapper.selectByUserIdAndTableId(requestUser.getUserId(), requestUser.getUserType().getValue(), tableId);
        if (tableColumnEntity == null) {
            tableColumnEntity = new TableColumnEntity();
            tableColumnEntity.setTableId(tableId);
            tableColumnEntity.setUserId(requestUser.getUserId());
            tableColumnEntity.setUserType(requestUser.getUserType().getValue());

            tableColumnEntity.setColumns(JSONArray.toJSONString(updateForm.getColumnList()));
            tableColumnMapper.insert(tableColumnEntity);
        } else {
            tableColumnEntity.setColumns(JSONArray.toJSONString(updateForm.getColumnList()));
            tableColumnMapper.updateById(tableColumnEntity);
        }
        return ApiResponse.ok();
    }

    /**
     * 删除表格列
     *
     * @return
     */
    public ApiResponse<String> deleteTableColumn(RequestUser requestUser, Integer tableId) {
        tableColumnMapper.deleteTableColumn(requestUser.getUserId(), requestUser.getUserType().getValue(), tableId);
        return ApiResponse.ok();
    }
}
