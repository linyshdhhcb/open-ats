import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { Opening } from '/@/types/opening/opening-types';

type Action = 'OPENING_CREATE' | 'OPENING_READ' | 'OPENING_REASSIGN';

export function allowedDepartments(company: RecruitingCompany, employeeId: number, action: Action) {
  return company.departmentIds.filter(id => company.assignments.some(grant =>
    grant.employeeId === employeeId && grant.companyId === company.companyId &&
    grant.status === 'ACTIVE' && (grant.departmentId == null || grant.departmentId === id) &&
    (grant.roleCode === 'R03' || (grant.roleCode === 'R04' && action !== 'OPENING_REASSIGN')) &&
    grant.actions.includes(action)
  ));
}

export function canReassign(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return company.companyId === opening.companyId &&
    company.assignments.some(grant =>
      grant.companyId === company.companyId && grant.employeeId === employeeId &&
      grant.roleCode === 'R03' && grant.status === 'ACTIVE' &&
      (grant.departmentId == null || grant.departmentId === opening.departmentId) &&
      grant.actions.includes('OPENING_REASSIGN') && grant.actions.includes('OPENING_READ')
    );
}

export function withinReadScope(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return company.companyId === opening.companyId && company.assignments.some(grant =>
    grant.companyId === company.companyId && grant.employeeId === employeeId && grant.status === 'ACTIVE' &&
    (grant.departmentId == null || grant.departmentId === opening.departmentId) &&
    grant.actions.includes('OPENING_READ') &&
    (grant.roleCode === 'R03' || (grant.roleCode === 'R04' && opening.ownerEmployeeId === employeeId && opening.ownerAssignmentId === grant.assignmentId))
  );
}
