import type { Opening } from '/@/types/opening/opening-types';
import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { Registration, ResumeSummary, SourceCode, Precision } from '/@/types/application/application-types';

export function resumeAccess(company: RecruitingCompany, employeeId: number, opening: Opening, query: boolean, write: boolean) {
  const owner = company.assignments.find(item =>
    company.companyId === opening.companyId && company.departmentIds.includes(opening.departmentId) &&
    item.companyId === opening.companyId && (item.departmentId == null || item.departmentId === opening.departmentId) &&
    item.employeeId === employeeId && opening.ownerEmployeeId === employeeId && item.assignmentId === opening.ownerAssignmentId &&
    (!opening.confidential || item.actions.includes('OPENING_CONFIDENTIAL_READ')) &&
    item.roleCode === 'R04' && item.status === 'ACTIVE' && item.actions.includes('OPENING_READ')
  );
  const read = !!owner && query && owner.actions.includes('APPLICATION_READ') && owner.actions.includes('RESUME_READ');
  const register = !!owner && opening.intakeStatus === 'ACCEPTING' && Number.isSafeInteger(opening.flowVersion) && opening.flowVersion > 0 && write && owner.actions.includes('APPLICATION_REGISTER');
  return {
    read, register,
    reuse: read && register && !!owner?.actions.includes('RESUME_REUSE'),
    contact: read && !!owner?.fields.includes('CONTACT'),
  };
}

export type ResumeAccess = ReturnType<typeof resumeAccess>;
export interface ResumeDraft {
  name: string;
  phone: string;
  email: string;
  resumeText: string;
  assetId?: string;
  bodyFormat?: 'PLAIN' | 'MARKDOWN';
  sourceCode?: SourceCode;
  intentConfirmed: boolean;
  evidenceRef: string;
  appliedDate?: string;
  precision: Precision;
  time?: string;
}

export function chinaDate(now = Date.now()) {
  return new Date(now + 8 * 3600000).toISOString().slice(0, 10);
}

export function materialBody(draft: ResumeDraft, contact: boolean, previous?: ResumeSummary) {
  const name = draft.name.trim();
  const phone = draft.phone.trim();
  const email = draft.email.trim();
  const resumeText = draft.resumeText.trim();
  const { sourceCode } = draft;
  if (!name || name.length > 80 || (previous && name !== previous.name)) return '请核对候选人姓名';
  if (!phone && !email) return '请至少填写手机号或邮箱中的一项';
  if (phone.length > 32 || email.length > 120 || (email && !/^[^@\s]+@[^@\s]+$/.test(email))) return '请核对联系方式';
  if (draft.assetId && !contact) return '简历附件授权已变更';
  if ((!resumeText && !draft.assetId) || resumeText.length > 10000) return '请填写本次简历正文或上传 PDF，正文最多 10000 字';
  if (!sourceCode || !['REFERRAL', 'EVENT', 'UNKNOWN'].includes(sourceCode)) return '请选择投递来源';
  return { name, sourceCode, resumeText, ...(draft.bodyFormat && { bodyFormat: draft.bodyFormat }),
    ...(draft.assetId && { assetId: draft.assetId }), ...(phone && { phone }), ...(email && { email }) };
}

export function registrationBody(draft: ResumeDraft, openingId: number, access: ResumeAccess,
  previous: ResumeSummary | undefined, requestId: string, now = Date.now()): Registration | string {
  if (!access.register || (previous && (!access.reuse || previous.openingId !== openingId))) return '无权执行本次录入';
  const material = materialBody(draft, access.contact, previous);
  if (typeof material === 'string') return material;
  const evidenceRef = draft.evidenceRef.trim();
  const { appliedDate, precision } = draft;
  if (!draft.intentConfirmed || !evidenceRef || evidenceRef.length > 120) return '请先确认本人应聘意向，并填写凭证编号';
  const date = new Date(appliedDate + 'T00:00:00Z');
  if (!appliedDate || !Number.isFinite(date.getTime()) || date.toISOString().slice(0, 10) !== appliedDate || appliedDate > chinaDate(now)) {
    return '请填写有效投递日期，不能晚于北京时间今天';
  }
  let appliedAt: string | undefined;
  if (precision === 'INSTANT') {
    if (!draft.time || !/^([01]\d|2[0-3]):[0-5]\d:[0-5]\d$/.test(draft.time)) return '请填写准确的投递时间';
    appliedAt = new Date(appliedDate + 'T' + draft.time + '+08:00').toISOString();
  }
  return {
    ...material, openingId, requestId, intentConfirmed: true, evidenceRef, precision, appliedDate,
    ...(appliedAt && { appliedAt }),
    ...(previous && { reuseApplicationId: previous.applicationId }),
  };
}
