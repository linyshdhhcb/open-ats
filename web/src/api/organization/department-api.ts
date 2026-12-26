/*
 * 部门
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { Draft } from '/@/types/api-types';
import type { Department } from '/@/types/organization/department-types';
import { getRequest, postRequest } from '/@/api/http-client';

export const departmentApi = {
  /**
   * 查询部门列表
   */
  getList: () => {
    return getRequest<Department[]>('/department/listAll');
  },

  /**
   * 查询部门树形列表
   */
  getTree: () => {
    return getRequest<Department[]>('/department/treeList');
  },

  /**
   * 添加部门
   */
  create: (param: Draft<Department>) => {
    return postRequest('/department/add', param);
  },
  /**
   * 更新部门信息
   */
  update: (param: Draft<Department>) => {
    return postRequest('/department/update', param);
  },
  /**
   * 删除
   */
  remove: (departmentId: number) => {
    return getRequest(`/department/delete/${departmentId}`);
  },
};
