import type { Assignment, RecruitingCompany } from '/@/types/recruiting/assignment-types';

export const actionLabels: Record<string, string> = {
  MANAGE_ASSIGNMENTS: '管理分工',
  OPENING_CREATE: '创建职位',
  OPENING_READ: '查看职位',
  APPLICATION_READ: '查看应聘',
};

export const fieldLabels: Record<string, string> = { CONTACT: '联系方式', SALARY: '薪资' };

export function positiveId(value: string): number | undefined {
  if (!/^[1-9]\d*$/.test(value.trim())) return;
  const id = Number(value);
  return Number.isSafeInteger(id) ? id : undefined;
}

export function departmentIds(value: string): number[] {
  const ids = value.trim().split(/[\s,，、]+/).map(positiveId);
  if (ids.some((id) => id === undefined)) return [];
  return [...new Set(ids.filter((id) => id !== undefined))];
}

export function canManage(company: RecruitingCompany | undefined, employeeId: number) {
  return !!company?.assignments.some((item) =>
    item.companyId === company.companyId && item.employeeId === employeeId && item.roleCode === 'R02' &&
    item.status === 'ACTIVE' && item.departmentId == null && item.actions.includes('MANAGE_ASSIGNMENTS')
  );
}

export function canRevoke(item: Assignment, company: RecruitingCompany | undefined, employeeId: number) {
  return item.companyId === company?.companyId && item.employeeId !== employeeId &&
    item.roleCode === 'R04' && item.status === 'ACTIVE' && canManage(company, employeeId);
}

// One in-memory identifier per confirmed operation, including a retry after a lost response.
export function requestId() {
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('');
}
