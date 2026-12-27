import type { MenuEntry } from './menu-types';

export interface Role {
  roleId: number;
  roleCode: string;
  roleName: string;
  remark?: string;
}

export interface ScopeChoice {
  dataScopeType: number;
  viewType: number;
}

export interface DataScope {
  dataScopeType: number;
  dataScopeTypeName: string;
  dataScopeTypeDesc: string;
  dataScopeTypeSort: number;
  viewTypeList: { viewType: number; viewTypeName: string; viewTypeLevel: number }[];
}

// 角色授权接口仅返回菜单树的标识和展示字段。
export interface RoleMenuNode extends Pick<MenuEntry, 'menuId' | 'parentId' | 'menuName' | 'menuType' | 'contextMenuId'> {
  children?: RoleMenuNode[];
}

export interface RoleMenus {
  roleId: number;
  menuTreeList: RoleMenuNode[];
  selectedMenuId: number[];
}

// 已删除或不存在的员工只返回关联 ID。
export interface RoleMember {
  employeeId: number;
  actualName?: string;
  phone?: string;
  loginName?: string;
  departmentName?: string;
  disabledFlag?: boolean;
}
