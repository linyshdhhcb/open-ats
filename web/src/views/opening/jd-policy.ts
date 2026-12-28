import type { JdBody, JdTemplate, TemplateWrite, RevisionWrite } from '/@/types/opening/jd-types';
import type { Opening } from '/@/types/opening/opening-types';
import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';

export function copyBody(body?: JdBody): JdBody {
  return {
    bodyFormat: body?.bodyFormat ?? 'MARKDOWN',
    responsibilities: body?.responsibilities ?? '',
    requirements: body?.requirements ?? '',
  };
}

function valid(body: JdBody) {
  return ['PLAIN', 'MARKDOWN'].includes(body.bodyFormat) &&
    [body.responsibilities, body.requirements].every(value => value.trim() && value.length <= 20000);
}

export function templateInScope(company: RecruitingCompany, row: JdTemplate) {
  return row.companyId === company.companyId && (row.departmentId == null || company.departmentIds.includes(row.departmentId));
}

export function applicable(opening: Opening, row: JdTemplate) {
  return row.status === 'ACTIVE' && row.companyId === opening.companyId &&
    (row.departmentId == null || row.departmentId === opening.departmentId) && row.revisionNo > 0 && row.templateId > 0;
}

export function revisionBody(opening: Opening, body: JdBody, selected: JdTemplate | undefined, requestId: string): RevisionWrite | string {
  if (!valid(body)) return '请填写职责和任职要求，每项不超过 20000 字';
  if (selected && !applicable(opening, selected)) return '模板已停用或不适用于本职位';
  return {
    ...copyBody(body), openingId: opening.openingId, expectedVersion: opening.version, requestId,
    ...(selected ? { templateId: selected.templateId, templateRevisionNo: selected.revisionNo } : {}),
  };
}

export interface TemplateDraft {
  scope?: TemplateWrite['scope'];
  departmentId?: number;
  name: string;
}

export function templateBody(company: RecruitingCompany, draft: TemplateDraft, body: JdBody, current: JdTemplate | undefined,
  disable: boolean, requestId: string): TemplateWrite | string {
  if (disable && !current) return '请选择当前模板';
  if (current && (!templateInScope(company, current) || current.status !== 'ACTIVE')) return '此模板不可修改';
  const { scope, departmentId } = draft;
  if (scope !== 'DEPARTMENT' && scope !== 'COMPANY') return '请明确选择适用范围';
  if (scope === 'DEPARTMENT' ? !departmentId || !company.departmentIds.includes(departmentId) : departmentId != null)
    return '请核对适用部门';
  if (current && (current.departmentId ?? undefined) !== departmentId) return '现有模板不能更改适用范围';
  const name = disable && current ? current.name : draft.name.trim();
  if (!name || name.length > 100) return '请填写不超过 100 字的模板名称';
  const content = disable && current ? current : body;
  if (!valid(content)) return '请填写职责和任职要求，每项不超过 20000 字';
  return {
    ...copyBody(content), companyId: company.companyId, templateId: current?.templateId,
    expectedVersion: current?.revisionNo ?? 0, scope, departmentId, name, requestId, status: disable ? 'DISABLED' : 'ACTIVE',
  };
}
