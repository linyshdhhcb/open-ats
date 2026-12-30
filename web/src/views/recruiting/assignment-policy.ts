import type { Assignment, GrantRole, GrantScope, RecruitingAction, RecruitingCompany, RecruitingField } from '/@/types/recruiting/assignment-types';

import catalog from '../../types/recruiting/recruiting-catalog.generated.json' with { type: 'json' };

export const actionLabels: Record<string, string> = { ...catalog.management, ...catalog.actions };
export const fieldLabels: Record<string, string> = catalog.fields;
export const grantRoles = Object.keys(catalog.roles) as GrantRole[];
const roles = catalog.roles as Record<GrantRole, { label: string; actions: RecruitingAction[]; fields: RecruitingField[] }>;
export function grantRoleLabel(role: Assignment['roleCode']) {
  if (role === 'R02') return '招聘管理员';
  return roles[role]?.label ?? '未知角色';
}
const groups = catalog.groups as { title: string; codes: RecruitingAction[] }[];

// A missing scope is not an implicit grant. Intersect the approved company list with the local role vocabulary.
export function grantOptions(role: GrantRole, scope?: GrantScope) {
  const approved = new Set(Array.isArray(scope?.grantableActions) ? scope.grantableActions : []);
  const options = Object.hasOwn(roles, role) ? roles[role] : undefined;
  const actions = options?.actions.filter(code => approved.has(code)) ?? [];
  if (role === 'R09' && !actions.includes('INTERVIEW_RESULT')) actions.length = 0;
  const fields = options?.fields.filter(code =>
    actions.length && Array.isArray(scope?.grantableFields) && scope.grantableFields.includes(code)) ?? [];
  const sections = groups.map(group => ({
    title: group.title, codes: group.codes.filter(code => actions.includes(code)),
  })).filter(group => group.codes.length);
  return { actions, fields, sections };
}

export function validateGrant(role: GrantRole, scope: GrantScope | undefined, actions: RecruitingAction[], fields: RecruitingField[]) {
  const available = grantOptions(role, scope);
  if (!available.actions.length) return '当前角色无可授权操作，请核对核准名单';
  if (!actions.length) return '请至少选择一项操作权限';
  if (actions.length > catalog.maximumActionsPerGrant || actions.length !== new Set(actions).size || fields.length !== new Set(fields).size ||
    actions.some(action => !available.actions.includes(action)) || fields.some(field => !available.fields.includes(field)) ||
    (role === 'R11' && (!fields.includes('SALARY') || !actions.includes('OFFER_APPROVE'))) ||
    (role === 'R09' && !actions.includes('INTERVIEW_RESULT'))) {
    return '所选权限与当前核准范围不符，请重新选择';
  }
}

export function configPermissions(company: RecruitingCompany | undefined, employeeId: number) {
  if (!canManage(company, employeeId) || !Array.isArray(company?.configActions)) return [];
  return Object.entries(catalog.configuration).filter(([key]) => company.configActions?.includes(key)).map(([, item]) => item.label);
}

export function effectiveStatus(item: Assignment, now = Date.now()) {
  if (item.status !== 'ACTIVE' || item.validUntil == null) return item.status;
  const end = Date.parse(item.validUntil);
  if (!Number.isFinite(end)) return 'INACTIVE';
  return end > now ? 'ACTIVE' : 'EXPIRED';
}

export function flowLibraryAccess(company: RecruitingCompany, employeeId: number, hasMenu: boolean) {
  return hasMenu && canManage(company, employeeId) && company.configActions?.includes('FLOW_READ') === true;
}

export function canManage(company: RecruitingCompany | undefined, employeeId: number, now = Date.now()) {
  return !!company?.assignments.some((item) =>
    item.companyId === company.companyId && item.employeeId === employeeId && item.roleCode === 'R02' &&
    effectiveStatus(item, now) === 'ACTIVE' && item.departmentId == null && item.actions.includes('MANAGE_ASSIGNMENTS')
  );
}

export function canRevoke(item: Assignment, company: RecruitingCompany | undefined, employeeId: number) {
  return item.companyId === company?.companyId && item.employeeId !== employeeId &&
    Object.hasOwn(roles, item.roleCode) && effectiveStatus(item) === 'ACTIVE' && canManage(company, employeeId);
}
