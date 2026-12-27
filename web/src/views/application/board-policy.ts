import type { AdvanceApplication, BoardCard } from '/@/types/application/application-types';
import type { Assignment, RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { Opening } from '/@/types/opening/opening-types';

export interface BoardAccess {
  openingId: number;
  advance: boolean;
  detail: boolean;
  contact: boolean;
}

export function boardGrants(company: RecruitingCompany, employeeId: number) {
  return company.assignments.filter(grant =>
    grant.employeeId === employeeId && grant.companyId === company.companyId &&
    grant.roleCode === 'R04' && grant.status === 'ACTIVE' &&
    (grant.departmentId == null || company.departmentIds.includes(grant.departmentId)) &&
    grant.actions.includes('OPENING_READ') && grant.actions.includes('APPLICATION_READ')
  );
}

export function ownerBoard(company: RecruitingCompany, employeeId: number, opening: Opening,
  query: boolean, advance: boolean): BoardAccess | undefined {
  if (company.companyId !== opening.companyId || opening.ownerEmployeeId !== employeeId ||
    !company.departmentIds.includes(opening.departmentId)) return;
  const grant = boardGrants(company, employeeId).find(item => item.assignmentId === opening.ownerAssignmentId &&
    (item.departmentId == null || item.departmentId === opening.departmentId));
  if (!grant) return;
  const detail = query && grant.actions.includes('RESUME_READ');
  return {
    openingId: opening.openingId, detail, contact: detail && grant.fields.includes('CONTACT'),
    advance: advance && grant.actions.includes('APPLICATION_ADVANCE'),
  };
}

// Only the server knows which applications were shared with this employee.
export function sharedBoard(openingId: number, grants: Assignment[], query: boolean): BoardAccess | undefined {
  if (!grants.length || !Number.isSafeInteger(openingId) || openingId < 1) return;
  return { openingId, advance: false, contact: false, detail: query && grants.some(g => g.actions.includes('RESUME_READ')) };
}

export function canAdvance(access: BoardAccess, row: BoardCard) {
  return access.advance && access.openingId === row.openingId && row.stage === 'SCREENING' && row.canAdvance === true;
}

export function advanceBody(access: BoardAccess, row: BoardCard, reason: string, requestId: string): AdvanceApplication | undefined {
  if (!canAdvance(access, row) || reason.trim().length > 200) return;
  return {
    applicationId: row.applicationId, expectedVersion: row.version, requestId, targetStage: 'INTERVIEW',
    ...(reason.trim() && { reason: reason.trim() }),
  };
}
