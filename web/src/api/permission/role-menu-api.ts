/*
 * 角色菜单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { RoleMenus } from '/@/types/permission/role-types';
import { getRequest, postRequest } from '/@/api/http-client';
export const roleMenuApi = {
  /**
   * @description: 获取角色关联菜单权限
   */
  getSelectedMenus: (roleId: number) => {
    return getRequest<RoleMenus>(`role/menu/getRoleSelectedMenu/${roleId}`);
  },
  /**
   * @description: 更新角色权限
   */
  update: (data: { roleId: number; menuIdList: number[] }) => {
    return postRequest('role/menu/updateRoleMenu', data);
  },
};
