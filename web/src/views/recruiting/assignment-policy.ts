import type { Assignment, GrantRole, GrantScope, RecruitingAction, RecruitingCompany, RecruitingField } from '/@/types/recruiting/assignment-types';

export const actionLabels: Record<string, string> = {
  MANAGE_ASSIGNMENTS: '管理分工',
  PRIVACY_REGISTER: '登记隐私请求',
  PRIVACY_ASSIGN: '分派隐私请求',
  PRIVACY_REVIEW: '审核隐私请求',
  PRIVACY_EXECUTE: '执行隐私请求',
  PRIVACY_DOWNLOAD: '交付个人副本',
  PRIVACY_POLICY: '维护留存规则',
  APPLICATION_MIGRATE: '迁移在途应聘',
  APPLICATION_MIGRATE_REVERT: '回退在途迁移',
  TRANSFER_EXPORT: '企业数据迁出',
  OPENING_CONFIDENTIAL_READ: '查看保密职位',
  OPENING_CONFIDENTIALITY: '调整保密范围',
  OPENING_BIND_FLOW: '绑定招聘流程',
  OPENING_REVISE_JD: '修订职位描述',
  OPENING_STOP_INTAKE: '停止收件',
  OPENING_RESUME_INTAKE: '恢复收件',
  OPENING_FREEZE_SEAT: '冻结名额',
  OPENING_UNFREEZE_SEAT: '解除冻结',
  OPENING_CLOSE: '关闭职位',
  OPENING_REOPEN: '重开职位',
  OPENING_RESOLVE_DISPOSITION: '办结关岗事项',
  OPENING_REASSIGN_DISPOSITION: '改派关岗事项',
  APPLICATION_RETURN_STAGE: '退回阶段',
  APPLICATION_ELIMINATE: '淘汰应聘',
  APPLICATION_REACTIVATE: '重新激活',
  APPLICATION_WITHDRAW: '登记撤回',
  APPLICATION_PAUSE: '暂停应聘',
  APPLICATION_RESUME: '恢复应聘',
  APPLICATION_CASE_READ: '查看转荐与更正',
  APPLICATION_CASE_CREATE: '发起转荐与更正',
  APPLICATION_CASE_DECISION: '办理转荐',
  APPLICATION_CORRECT: '确认错录更正',
  APPLICATION_METRIC_ADJUST: '调整统计归属',
  OFFER_APPROVE: '审批录用条款',
  OFFER_READ: '查看录用单',
  OFFER_RESPOND: '登记线下答复',
  OFFER_REASSIGN: '改派释放事项',
  OFFER_RELEASE: '核实释放名额',
  ONBOARD_EXPORT: '导出入职交接',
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

const configLabels: Record<string, string> = {
  BRAND_CONFIG: '发布官网品牌',
  FORM_READ: '查看表单', FORM_EDIT: '编辑表单', FORM_PUBLISH: '发布表单',
  FLOW_READ: '查看流程', FLOW_EDIT: '编辑流程', FLOW_PUBLISH: '发布流程', FLOW_RETIRE: '停用流程',
  TEMPLATE_QUERY: '查看职位模板', TEMPLATE_SAVE: '维护职位模板',
};

const shared: RecruitingAction[] = [
  'PRIVACY_REGISTER', 'TRANSFER_EXPORT',
  'OPENING_CREATE', 'OPENING_READ', 'APPLICATION_READ', 'OPENING_CONFIDENTIAL_READ', 'OPENING_CONFIDENTIALITY',
  'OPENING_BIND_FLOW', 'OPENING_REVISE_JD', 'OPENING_STOP_INTAKE', 'OPENING_RESUME_INTAKE',
  'OPENING_FREEZE_SEAT', 'OPENING_UNFREEZE_SEAT', 'OPENING_CLOSE', 'OPENING_REOPEN', 'OPENING_RESOLVE_DISPOSITION',
];
const permitted: Record<GrantRole, RecruitingAction[]> = {
  R03: [...shared, 'PRIVACY_ASSIGN', 'PRIVACY_REVIEW', 'PRIVACY_EXECUTE', 'PRIVACY_DOWNLOAD', 'PRIVACY_POLICY', 'OPENING_REASSIGN', 'OFFER_REASSIGN', 'OPENING_REASSIGN_DISPOSITION'],
  R04: [...shared, 'APPLICATION_MIGRATE', 'APPLICATION_MIGRATE_REVERT', 'APPLICATION_REGISTER', 'APPLICATION_ADVANCE', 'RESUME_READ', 'RESUME_REUSE',
    'INTERVIEW_SCHEDULE', 'INTERVIEW_ATTENDANCE', 'OFFER_READ', 'OFFER_ISSUE', 'OFFER_CREATE', 'SALARY_WRITE',
    'OFFER_RESPOND', 'OFFER_RELEASE', 'OFFER_ARRIVAL', 'ONBOARD_EXPORT', 'APPLICATION_RETURN_STAGE', 'APPLICATION_ELIMINATE',
    'APPLICATION_REACTIVATE', 'APPLICATION_WITHDRAW', 'APPLICATION_PAUSE', 'APPLICATION_RESUME', 'APPLICATION_CASE_READ',
    'APPLICATION_CASE_CREATE', 'APPLICATION_CASE_DECISION', 'APPLICATION_CORRECT', 'APPLICATION_METRIC_ADJUST'],
  R11: ['OFFER_APPROVE'],
  R09: ['INTERVIEW_RESULT', 'INTERVIEW_ATTENDANCE'],
};

const groups: { title: string; codes: RecruitingAction[] }[] = [
  { title: '数据管理', codes: ['PRIVACY_REGISTER', 'PRIVACY_ASSIGN', 'PRIVACY_REVIEW', 'PRIVACY_EXECUTE',
    'PRIVACY_DOWNLOAD', 'PRIVACY_POLICY', 'TRANSFER_EXPORT', 'APPLICATION_MIGRATE', 'APPLICATION_MIGRATE_REVERT'] },
  { title: '职位与保密', codes: ['OPENING_READ', 'OPENING_CREATE', 'OPENING_REASSIGN', 'OPENING_REVISE_JD',
    'OPENING_BIND_FLOW', 'OPENING_CONFIDENTIAL_READ', 'OPENING_CONFIDENTIALITY'] },
  { title: '收件与名额', codes: ['OPENING_STOP_INTAKE', 'OPENING_RESUME_INTAKE', 'OPENING_FREEZE_SEAT', 'OPENING_UNFREEZE_SEAT'] },
  { title: '关岗与续办', codes: ['OPENING_CLOSE', 'OPENING_REOPEN', 'OPENING_RESOLVE_DISPOSITION', 'OPENING_REASSIGN_DISPOSITION'] },
  { title: '简历与应聘', codes: ['RESUME_READ', 'RESUME_REUSE', 'APPLICATION_READ', 'APPLICATION_REGISTER'] },
  { title: '流程办理', codes: ['APPLICATION_ADVANCE', 'APPLICATION_RETURN_STAGE', 'APPLICATION_PAUSE', 'APPLICATION_RESUME',
    'APPLICATION_ELIMINATE', 'APPLICATION_REACTIVATE', 'APPLICATION_WITHDRAW'] },
  { title: '转荐与更正', codes: ['APPLICATION_CASE_READ', 'APPLICATION_CASE_CREATE', 'APPLICATION_CASE_DECISION',
    'APPLICATION_CORRECT', 'APPLICATION_METRIC_ADJUST'] },
  { title: '面试', codes: ['INTERVIEW_SCHEDULE', 'INTERVIEW_RESULT', 'INTERVIEW_ATTENDANCE'] },
  { title: '录用与入职', codes: ['OFFER_APPROVE', 'OFFER_READ', 'OFFER_CREATE', 'SALARY_WRITE', 'OFFER_ISSUE', 'OFFER_RESPOND',
    'OFFER_REASSIGN', 'OFFER_RELEASE', 'OFFER_ARRIVAL', 'ONBOARD_EXPORT'] },
];

// A missing scope is not an implicit grant. Intersect the approved company list with the local role vocabulary.
export function grantOptions(role: GrantRole, scope?: GrantScope) {
  const approved = new Set(Array.isArray(scope?.grantableActions) ? scope.grantableActions : []);
  const actions = Array.isArray(permitted[role]) ? permitted[role].filter(code => approved.has(code)) : [];
  if (role === 'R09' && !actions.includes('INTERVIEW_RESULT')) actions.length = 0;
  const fields = (['CONTACT', 'SALARY'] as RecruitingField[]).filter(code =>
    role !== 'R09' && (role !== 'R11' || code === 'SALARY') && actions.length && Array.isArray(scope?.grantableFields) && scope.grantableFields.includes(code));
  const sections = groups.map(group => ({
    title: group.title, codes: group.codes.filter(code => actions.includes(code)),
  })).filter(group => group.codes.length);
  return { actions, fields, sections };
}

export function validateGrant(role: GrantRole, scope: GrantScope | undefined, actions: RecruitingAction[], fields: RecruitingField[]) {
  const available = grantOptions(role, scope);
  if (!available.actions.length) return '当前角色无可授权操作，请核对核准名单';
  if (!actions.length) return '请至少选择一项操作权限';
  if (actions.length > 52 || actions.length !== new Set(actions).size || fields.length !== new Set(fields).size ||
    actions.some(action => !available.actions.includes(action)) || fields.some(field => !available.fields.includes(field)) ||
    (role === 'R11' && (!fields.includes('SALARY') || !actions.includes('OFFER_APPROVE'))) ||
    (role === 'R09' && !actions.includes('INTERVIEW_RESULT'))) {
    return '所选权限与当前核准范围不符，请重新选择';
  }
}

export function configPermissions(company: RecruitingCompany | undefined, employeeId: number) {
  if (!canManage(company, employeeId) || !Array.isArray(company?.configActions)) return [];
  return Object.keys(configLabels).filter(key => company.configActions?.includes(key)).map(key => configLabels[key]);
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
    (item.roleCode === 'R11' || item.roleCode === 'R09' || item.roleCode === 'R04' || item.roleCode === 'R03') && effectiveStatus(item) === 'ACTIVE' && canManage(company, employeeId);
}
