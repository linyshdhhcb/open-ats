import type { Assignment, RecruitingCompany } from '/@/types/recruiting/assignment-types';

export const actionLabels: Record<string, string> = {
  MANAGE_ASSIGNMENTS: '管理分工',
  OFFER_READ: '查看录用单',
  OFFER_RESPOND: '登记线下答复',
  OFFER_REASSIGN: '改派释放事项',
  OFFER_RELEASE: '核实释放名额',
  OFFER_ARRIVAL: '核实到岗',
  OFFER_ISSUE: '发放录用单',
  OFFER_CREATE: '创建录用草稿',
  SALARY_WRITE: '填写报价',
  OPENING_CREATE: '创建职位',
  OPENING_REASSIGN: '改派职位负责人',
  OPENING_READ: '查看职位',
  INTERVIEW_SCHEDULE: '安排面试',
  INTERVIEW_ATTENDANCE: '登记出席',
  INTERVIEW_RESULT: '填写评价',
  APPLICATION_ADVANCE: '推进应聘',
  APPLICATION_REGISTER: '手录应聘',
  RESUME_READ: '查看简历',
  RESUME_REUSE: '复用本岗档案',
  APPLICATION_READ: '查看应聘',
};

export const fieldLabels: Record<string, string> = { CONTACT: '联系方式', SALARY: '薪资' };

export function canManage(company: RecruitingCompany | undefined, employeeId: number) {
  return !!company?.assignments.some((item) =>
    item.companyId === company.companyId && item.employeeId === employeeId && item.roleCode === 'R02' &&
    item.status === 'ACTIVE' && item.departmentId == null && item.actions.includes('MANAGE_ASSIGNMENTS')
  );
}

export function canRevoke(item: Assignment, company: RecruitingCompany | undefined, employeeId: number) {
  return item.companyId === company?.companyId && item.employeeId !== employeeId &&
    (item.roleCode === 'R09' || item.roleCode === 'R04' || item.roleCode === 'R03') && item.status === 'ACTIVE' && canManage(company, employeeId);
}
