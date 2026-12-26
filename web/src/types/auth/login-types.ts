import type { MenuEntry } from '../permission/menu-types';

export interface LoginForm {
  loginName: string;
  password: string;
  loginDevice: number;
  captchaCode: string;
  captchaUuid: string;
  emailCode?: string;
}

export interface SessionInfo {
  token: string;
  employeeId: number;
  actualName: string;
  loginName: string;
  avatar: string;
  phone: string;
  gender: number;
  positionId?: number;
  email: string;
  departmentId: number;
  departmentName: string;
  administratorFlag: boolean;
  needUpdatePwdFlag: boolean;
  lastLoginIp: string;
  lastLoginIpRegion: string;
  lastLoginUserAgent: string;
  lastLoginTime: string;
  disabledFlag: boolean;
  remark?: string;
  menuList: MenuEntry[];
}
