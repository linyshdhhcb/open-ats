/*
 * @Description:表格自定义列
 * @version:
 * @Author: zhuoda
 * @Date: 2022-08-17 23:32:36
 * @LastEditors: zhuoda
 * @LastEditTime: 2022-08-21
 */
import type { SavedColumn } from '/@/types/system/table-column-types';
import { postRequest, getRequest } from '/@/api/http-client';

export const tableColumnApi = {
  // 修改表格列 @author zhuoda
  update: (param: { tableId: number; columnList: SavedColumn[] }) => {
    return postRequest('/support/tableColumn/update', param);
  },

  // 查询表格列 @author zhuoda
  getList: (tableId: number) => {
    return getRequest<string | null>(`/support/tableColumn/getColumns/${tableId}`);
  },

  // 删除表格列 @author zhuoda
  remove: (tableId: number) => {
    return getRequest(`/support/tableColumn/delete/${tableId}`);
  },
};
