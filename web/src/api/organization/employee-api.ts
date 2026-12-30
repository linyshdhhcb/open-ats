/*
 *  员工
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { Page, Draft } from '/@/types/api-types';
import type { Employee, EmployeeForm, EmployeeQuery, EmployeeRoleOption } from '/@/types/organization/employee-types';
import { getRequest, postEncryptRequest, postRequest } from '/@/api/http-client';

export const employeeApi = {
  getAssignableRoles: () => getRequest<EmployeeRoleOption[]>('/role/assignable'),
  /**
   * 查询所有员工
   */
  getList: (params?: { disabledFlag?: boolean | number }) => {
    return getRequest<Employee[]>('/employee/queryAll', params);
  },
  /**
   * 员工管理查询
   */
  getPage: (params: EmployeeQuery) => {
    return postRequest<Page<Employee>>('/employee/query', params);
  },
  /**
   * 添加员工
   */
  create: (params: Draft<EmployeeForm>) => {
    return postRequest('/employee/add', params);
  },
  /**
   * 更新员工信息
   */
  update: (params: Draft<EmployeeForm>) => {
    return postRequest('/employee/update', params);
  },
  /**
   * 更新员工个人中心信息
   */
  updateProfile: (params: Draft<Pick<Employee, 'actualName' | 'phone' | 'gender' | 'email' | 'positionId' | 'remark'>>) => {
    const { actualName, phone, gender, email, positionId, remark } = params;
    return postRequest('/employee/update/center', { actualName, phone, gender, email, positionId, remark });
  },
  /**
   * 更新登录人头像
   */
  updateAvatar: (params: { avatar: string }) => {
    return postRequest('/employee/update/avatar', params);
  },
  /**
   * 批量删除员工
   */
  batchRemove: (employeeIdList: number[]) => {
    return postRequest('/employee/update/batch/delete', employeeIdList);
  },
  /**
   * 批量调整员工部门
   */
  batchUpdateDepartment: (updateParam: { employeeIdList: number[]; departmentId: number }) => {
    return postRequest('/employee/update/batch/department', updateParam);
  },
  /**
   * 重置员工密码
   */
  resetPassword: (employeeId: number) => {
    return getRequest(`/employee/update/password/reset/${employeeId}`);
  },
  /**
   * 修改密码
   */
  updatePassword: (param: { oldPassword: string; newPassword: string }) => {
    return postEncryptRequest('/employee/update/password', param);
  },
  /**
   * 获取密码复杂度
   */
  getPasswordComplexityEnabled: () => {
    return getRequest<boolean>('/employee/getPasswordComplexityEnabled');
  },
  /**
   * 更新员工禁用状态
   */
  toggleDisabled: (employeeId: number) => {
    return getRequest(`/employee/update/disabled/${employeeId}`);
  },
};
