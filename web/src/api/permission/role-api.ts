/*
 * 角色
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page, Draft } from '/@/types/api-types';
import type { Role, ScopeChoice, DataScope } from '/@/types/permission/role-types';
import type { Employee } from '/@/types/organization/employee-types';
import { getRequest, postRequest } from '/@/api/http-client';

export const roleApi = {
  /**
   * @description: 获取所有角色
   */
  getList: () => {
    return getRequest<Role[]>('/role/getAll');
  },
  /**
   * @description:添加角色
   */
  create: (data: Draft<Role>) => {
    return postRequest('/role/add', data);
  },
  /**
   * @description:更新角色
   */
  update: (data: Draft<Role>) => {
    return postRequest('/role/update', data);
  },
  /**
   * @description: 删除角色
   */
  remove: (roleId: number) => {
    return getRequest(`/role/delete/${roleId}`);
  },
  /**
   * @description: 批量设置某角色数据范围
   */
  updateDataScope: (data: { roleId: number; dataScopeItemList: ScopeChoice[] }) => {
    return postRequest('/role/dataScope/updateRoleDataScopeList', data);
  },
  /**
   * @description: 获取当前系统所配置的所有数据范围
   */
  getDataScopeList: () => {
    return getRequest<DataScope[]>('/dataScope/list');
  },
  /**
   * @description: 获取某角色所设置的数据范围
   */
  getDataScopeByRoleId: (roleId: number) => {
    return getRequest<ScopeChoice[]>(`/role/dataScope/getRoleDataScopeList/${roleId}`);
  },
  /**
   * @description: 获取角色成员-员工列表
   */
  getEmployeePage: (params: PageQuery & { roleId?: number; keywords?: string }) => {
    return postRequest<Page<Employee>>('/role/employee/queryEmployee', params);
  },
  /**
   * @description: 从角色成员列表中移除员工
   */
  removeEmployee: (employeeId: number, roleId: number) => {
    return getRequest('/role/employee/removeEmployee?employeeId=' + employeeId + '&roleId=' + roleId);
  },
  /**
   * @description: 从角色成员列表中批量移除员工
   */
  batchRemoveEmployees: (data: { roleId: number; employeeIdList: number[] }) => {
    return postRequest('/role/employee/batchRemoveRoleEmployee', data);
  },
  /**
   * @description: 根据角色id获取角色员工列表(无分页)
   */
  getEmployees: (roleId: number) => {
    return getRequest<Employee[]>(`/role/employee/getAllEmployeeByRoleId/${roleId}`);
  },
  /**
   * @description: 角色成员列表中批量添加员工
   */
  batchAddEmployees: (data: { roleId: number; employeeIdList: number[] }) => {
    return postRequest('/role/employee/batchAddRoleEmployee', data);
  },
};
