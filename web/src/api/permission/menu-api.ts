/*
 * 菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { Draft } from '/@/types/api-types';
import type { MenuEntry } from '/@/types/permission/menu-types';
import { getRequest, postRequest } from '/@/api/http-client';

export const menuApi = {
  /**
   * 添加菜单
   */
  create: (param: Draft<MenuEntry>) => {
    return postRequest('/menu/add', param);
  },

  /**
   * 更新菜单
   */
  update: (param: Draft<MenuEntry>) => {
    return postRequest('/menu/update', param);
  },

  /**
   * 批量删除菜单
   */
  batchRemove: (menuIdList: number[]) => {
    return getRequest(`/menu/batchDelete?menuIdList=${menuIdList}`);
  },

  /**
   * 查询所有菜单列表
   */
  getList: () => {
    return getRequest<MenuEntry[]>('/menu/query');
  },

  /**
   * 查询菜单树
   */
  getTree: (onlyMenu: boolean) => {
    return getRequest<MenuEntry[]>(`/menu/tree?onlyMenu=${onlyMenu}`);
  },
};
