/*
 *  表格列设置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { TableColumn, SavedColumn } from '/@/types/system/table-column-types';
import sortBy from 'lodash/sortBy.js';

// 服务端返回 JSON 字符串。旧配置缺字段时保留原始列，避免把整张表隐藏。
export function parseSavedColumns(data: string | null): SavedColumn[] {
  if (!data) return [];
  const parsed: unknown = JSON.parse(data);
  if (!Array.isArray(parsed)) return [];
  return parsed.filter(
    (item: unknown): item is SavedColumn =>
      typeof item === 'object' &&
      item !== null &&
      'columnKey' in item &&
      typeof item.columnKey === 'string' &&
      'sort' in item &&
      typeof item.sort === 'number' &&
      'showFlag' in item &&
      typeof item.showFlag === 'boolean' &&
      (!('width' in item) || item.width == null || typeof item.width === 'number')
  );
}

/** 将原始表格列和用户保存的列合并、排序。 */
export function mergeColumn(originalTableColumnArray: TableColumn[], userTableColumnArray: SavedColumn[]) {
  let saveFlag = false;
  //第一步：将用户的列数据转为Map，以后备使用
  const userTableColumnMap = new Map<string, SavedColumn>();
  for (const item of userTableColumnArray) {
    if (item.columnKey) userTableColumnMap.set(item.columnKey, item);
  }

  //第二步：以前端的table columns列为基础，将用户后端的数据填充到前端表格列里
  let fontColumnSort = 1;
  let newColumns: TableColumn[] = [];
  for (const fontColumn of originalTableColumnArray) {
    //原始表格列默认显示
    fontColumn.columnKey = fontColumn.dataIndex;
    fontColumn.showFlag = true;
    fontColumn.sort = fontColumnSort;

    // 如果用户存在此列，则覆盖 sort和width、showFlag字段
    let userColumn = userTableColumnMap.get(fontColumn.columnKey);
    if (userColumn) {
      fontColumn.sort = userColumn.sort;
      fontColumn.showFlag = userColumn.showFlag;
      if (fontColumn.dragAndDropFlag) {
        saveFlag = true;
        delete fontColumn.dragAndDropFlag;
      } else {
        if (userColumn.width) {
          fontColumn.width = userColumn.width;
        }
      }
    }
    newColumns.push(fontColumn);
    fontColumnSort++;
  }

  //第三步：前端列进行排序
  newColumns = sortBy(newColumns, (e) => e.sort);
  return {
    newColumns,
    saveFlag,
  };
}
