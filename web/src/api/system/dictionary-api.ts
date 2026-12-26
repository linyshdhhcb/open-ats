/*
 * 字典
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page, Draft } from '/@/types/api-types';
import type { Dictionary, DictItem } from '/@/types/system/dictionary-types';
import { postRequest, getRequest } from '/@/api/http-client';

export const dictionaryApi = {
  // 分页查询
  getPage: (param: PageQuery & { keywords?: string; disabledFlag?: boolean }) => {
    return postRequest<Page<Dictionary>>('/support/dict/queryPage', param);
  },

  // 添加
  create: (param: Draft<Dictionary>) => {
    return postRequest('/support/dict/add', param);
  },

  // 更新
  update: (param: Draft<Dictionary>) => {
    return postRequest('/support/dict/update', param);
  },

  // 字典-删除-
  batchRemove: (dictIdList: number[]) => {
    return postRequest('/support/dict/batchDelete', dictIdList);
  },

  // 字典 启用 禁用
  toggleDisabled: (dictId: number) => {
    return getRequest(`/support/dict/updateDisabled/${dictId}`);
  },

  // ------------- 查询字典数据 -------------

  // 字典数据 分页查询
  getItems: (dictId: number) => {
    return getRequest<DictItem[]>(`/support/dict/dictData/queryDictData/${dictId}`);
  },

  // 字典数据 添加 -
  createItem: (param: Draft<DictItem>) => {
    return postRequest('/support/dict/dictData/add', param);
  },

  // 字典数据 更新-
  updateItem: (param: Draft<DictItem>) => {
    return postRequest('/support/dict/dictData/update', param);
  },

  // 字典数据-删除-
  batchRemoveItems: (dictDataIdList: number[]) => {
    return postRequest('/support/dict/dictData/batchDelete', dictDataIdList);
  },

  // 字典数据 启用 禁用
  toggleItemDisabled: (dictDataId: number) => {
    return getRequest(`/support/dict/dictData/updateDisabled/${dictDataId}`);
  },
};
