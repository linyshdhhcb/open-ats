import type { Assignment } from '/@/types/recruiting/assignment-types';
import type { Opening } from '/@/types/opening/opening-types';
import type { CloseItem, ClosePreview, Disposition, DispositionBody, DispositionDecision, LifecycleAction,
  CloseBody, ReopenBody, Selection } from '/@/types/opening/lifecycle-types';

export const commandLabels = { close: '关岗', reopen: '重开', resolveDisposition: '结案', reassignDisposition: '改派' };
export const workKinds = { APPLICATION: '应聘', PAUSE: '暂停', INTERVIEW: '面试', CASE: '跨岗事项', DRAFT: '录用草稿', OFFER: '录用承诺' };
export const decisions = { CONTINUE: '授权续办', RESOLVED: '已办结', TRANSFERRED: '已转荐' };
export const states: Record<string, string> = {
  PENDING: '待处理', OPEN: '进行中', ACTIVE: '进行中', PAUSED: '暂停中', PENDING_RELEASE: '待释放',
  WAIT_RESPONSE: '待答复', PENDING_ARRIVAL: '待入职', VERIFIED: '已核实', DRAFT: '草稿', ACCEPTED: '已接受',
  REJECTED: '已拒绝', ISSUED: '已发放', PRESENT: '已出席', SCHEDULED: '已预约', SCREENING: '初筛', INTERVIEW: '面试',
};
const actions = { close: 'OPENING_CLOSE', reopen: 'OPENING_REOPEN', resolveDisposition: 'OPENING_RESOLVE_DISPOSITION',
  reassignDisposition: 'OPENING_REASSIGN_DISPOSITION' };
const positive = (value?: number): value is number => !!value && Number.isSafeInteger(value) && value > 0;
const validRef = (value: string) => value.length <= 120 && /^[\p{L}\p{Nd}][\p{L}\p{Nd}._-]*$/u.test(value);

export function lifecycleAccess(job: Opening, readable: Assignment[], has: (menu: string) => boolean) {
  const can = (action: LifecycleAction) => has('opening:query') && has('opening:' + action) &&
    !!job.allowedActions?.includes(actions[action]) &&
    readable.some(grant => grant.actions.includes(actions[action]) && (action !== 'reassignDisposition' || grant.roleCode === 'R03'));
  const close = can('close');
  const resolve = can('resolveDisposition');
  const reassign = can('reassignDisposition');
  return {
    close: close && (job.intakeStatus === 'ACCEPTING' || job.intakeStatus === 'STOPPED'),
    reopen: can('reopen') && job.intakeStatus === 'CLOSED',
    list: close || resolve || reassign,
    resolveDisposition: resolve,
    reassignDisposition: reassign,
  };
}

export function canAct(access: ReturnType<typeof lifecycleAccess>, action: LifecycleAction, row?: Disposition) {
  if (!access[action]) return false;
  if (action === 'close' || action === 'reopen') return !row;
  if (!row || row.status !== 'PENDING' || !positive(row.periodId) || !positive(row.dispositionId) || !positive(row.version)) return false;
  return action === 'resolveDisposition' ? row.canResolve === true :
    row.canReassign === true && positive(row.nextHandlerAssignmentId) && row.nextHandlerAssignmentId !== row.handlerAssignmentId;
}

export function decisionOptions(item: CloseItem) {
  if (!Array.isArray(item.decisionOptions)) return [];
  return item.decisionOptions.filter(code => code === 'CONTINUE' ? positive(item.handlerAssignmentId) :
    code === 'TRANSFERRED' ? positive(item.caseId) : code === 'RESOLVED').map(value => ({
    label: decisions[value] + (value === 'CONTINUE' ? ' · 分工 #' + item.handlerAssignmentId :
      value === 'TRANSFERRED' ? ' · 事项 #' + item.caseId : ''),
    value,
  }));
}

export function completePreview(preview: ClosePreview) {
  return (typeof preview.previewDigest === 'string' || !!preview.blockers?.length) && Array.isArray(preview.items) && Array.isArray(preview.blockers) && Array.isArray(preview.disabledModules) &&
    new Set(preview.items.map(item => item.objectType + ':' + item.objectId)).size === preview.items.length &&
    preview.items.every(item => Object.hasOwn(workKinds, item.objectType) && positive(item.objectId) &&
      (item.objectVersion == null || positive(item.objectVersion)) && !!item.objectDigest?.trim() && Array.isArray(item.decisionOptions));
}

export interface Choice { decision?: DispositionDecision; resolutionRef: string }
export function selection(item: CloseItem, choice?: Choice): Selection | undefined {
  if (!choice?.decision || !decisionOptions(item).some(option => option.value === choice.decision)) return;
  const { objectType, objectId, objectVersion, objectDigest } = item;
  const key = { objectType, objectId, objectVersion, objectDigest, decision: choice.decision };
  if (choice.decision === 'CONTINUE') return { ...key, handlerAssignmentId: item.handlerAssignmentId };
  if (choice.decision === 'TRANSFERRED') return { ...key, caseId: item.caseId };
  const resolutionRef = choice.resolutionRef.trim();
  if (validRef(resolutionRef)) return { ...key, resolutionRef };
}

export function lifecycleBody(job: Opening, access: ReturnType<typeof lifecycleAccess>, action: LifecycleAction,
  input: string, requestId: string, row?: Disposition, evidence = '', preview?: ClosePreview, choices: Choice[] = []):
  ReopenBody | CloseBody | DispositionBody | string {
  if (!positive(job.openingId) || !canAct(access, action, row)) return '办理范围已变化，请重新核实';
  const reason = input.trim();
  if (!reason || reason.length > 200) return '请填写办理原因，最多 200 字';
  const base = { openingId: job.openingId, requestId, reason };
  if (row) {
    const key = { ...base, dispositionId: row.dispositionId, periodId: row.periodId, expectedVersion: row.version };
    if (action === 'reassignDisposition') return { ...key, nextHandlerAssignmentId: row.nextHandlerAssignmentId };
    const resolutionRef = evidence.trim();
    if (!validRef(resolutionRef)) return '请核对办结依据编号';
    return { ...key, resolutionRef };
  }
  if (!positive(job.periodId) || !positive(job.version)) return '请重新核实开放轮次';
  const key = { ...base, periodId: job.periodId, expectedVersion: job.version };
  if (action === 'reopen') return positive(job.availableCount) ? key : '请先核实可承诺席位';
  if (!preview || !completePreview(preview) || preview.blockers.length || !preview.previewDigest ||
    choices.length !== preview.items.length) return '请核实全部关岗事项并解除阻断';
  const dispositions: Selection[] = [];
  for (const [i, item] of preview.items.entries()) {
    const value = selection(item, choices[i]);
    if (!value) return '请核对第 ' + (i + 1) + ' 项的处置方式和所需依据';
    dispositions.push(value);
  }
  return { ...key, previewDigest: preview.previewDigest, dispositions };
}
