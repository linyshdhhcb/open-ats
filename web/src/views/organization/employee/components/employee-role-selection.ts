import type { Employee, EmployeeRoleOption } from '/@/types/organization/employee-types';

// 缺少完整的角色投影时不能提交替换列表。空数组则表示已确认该员工没有角色。
export function employeeRoles(row: Employee | undefined, canRead: boolean): EmployeeRoleOption[] | undefined {
  if (!row) return [];
  if (!canRead || !row.roleIdList || !row.roleNameList || row.roleIdList.length !== row.roleNameList.length) return;
  const names = row.roleNameList;
  return row.roleIdList.map((roleId, index) => ({ roleId, roleName: names[index] }));
}

interface RoleChanges {
  initial?: EmployeeRoleOption[];
  assignable: EmployeeRoleOption[];
  selected: number[];
  canAdd: boolean;
  canRemove: boolean;
}

/** 员工更新采用全量替换。仅在有明确变更时提交，保留未修改及无权移除的存量关系。 */
export function roleChanges({ initial, assignable, selected, canAdd, canRemove }: RoleChanges) {
  if (!initial || (!canAdd && !canRemove)) return {};
  const desired = new Set(selected);
  const existing = new Set(initial.map((role) => role.roleId));
  const retained = initial.filter((role) => !canRemove || !role.roleName || desired.has(role.roleId));
  const added = canAdd ? assignable.filter((role) => !existing.has(role.roleId) && desired.has(role.roleId)) : [];
  if (retained.length === initial.length && added.length === 0) return {};
  return { roleIdList: [...retained, ...added].map((role) => role.roleId) };
}
