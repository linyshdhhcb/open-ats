import type { PageQuery } from '../api-types';

export interface Employee {
  employeeId: number;
  loginName: string;
  actualName: string;
  gender: number;
  phone: string;
  email: string;
  departmentId: number;
  departmentName: string;
  positionId?: number;
  positionName?: string;
  disabledFlag: boolean;
  administratorFlag: boolean;
  roleIdList?: number[];
  roleNameList?: string[];
  createTime: string;
  remark?: string;
}

export type EmployeeForm = Pick<Employee, 'loginName' | 'actualName' | 'phone' | 'email' | 'gender' | 'positionId' | 'remark' | 'roleIdList'> & {
  employeeId?: number;
  departmentId?: number;
  disabledFlag: boolean | number;
};

export interface EmployeeRoleOption {
  roleId: number;
  roleName: string;
}

export interface EmployeeQuery extends PageQuery {
  keyword?: string;
  disabledFlag?: boolean | number;
  departmentId?: number;
  employeeIdList?: number[];
}
