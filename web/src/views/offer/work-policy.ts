import type { Offer, WorkAction, WorkCommand, WorkStatus } from '/@/types/offer/offer-types';
import type { OfferAccess } from './offer-policy';

export const actionLabels: Record<WorkAction, string> = {
  respondOffline: '登记线下答复', reassign: '改派释放事项', confirmRelease: '核实释放名额', confirmArrival: '核实到岗',
};
export const statusLabels: Record<WorkStatus, string> = {
  PENDING_RELEASE: '待核实释放', RELEASED: '已释放', PENDING_ARRIVAL: '待入职', ARRIVED: '已到岗',
};
export const offerLabels: Record<Offer['status'], string> = {
  DRAFT: '草稿', ISSUED: '已发放', ACCEPTED: '已接受', REJECTED: '已拒绝',
};

export interface WorkForm {
  decision?: 'ACCEPT' | 'REJECT';
  respondedAt: string;
  employee: string;
  actualDate?: string | null;
  revoked: boolean;
  evidence: string;
}

export function permitted(action: WorkAction, access: OfferAccess, row: Offer) {
  if (!access[action] || !row.occupationId) return false;
  if (action === 'respondOffline') return row.status === 'ISSUED' && !row.responseId && row.canRespond === true &&
    row.issueSeq != null && Number.isSafeInteger(row.issueSeq) && row.issueSeq > 0;
  if (action === 'confirmArrival') return !row.withdrawalPending && row.status === 'ACCEPTED' && row.workStatus === 'PENDING_ARRIVAL' &&
    !!row.onboardingId && row.canConfirmArrival === true;
  if (row.status !== 'REJECTED' || row.workStatus !== 'PENDING_RELEASE' || !row.responseId) return false;
  return action === 'reassign' ? row.canReassign === true && !!row.handlerAssignmentId : row.canRelease === true;
}

export function beijing(now: number) {
  return new Date(now + 8 * 3600000).toISOString().slice(0, 19).replace('T', ' ');
}

export function workCommand(action: WorkAction, access: OfferAccess, row: Offer, form: WorkForm,
  requestId: string, now = Date.now()): WorkCommand | string {
  if (!permitted(action, access, row) || !row.occupationId) return '无权办理或状态已变化，请刷新详情';
  const evidence = form.evidence.trim();
  if (!evidence || evidence.length > 200) return '请填写 1 至 200 字核验依据';
  const common = { offerId: row.offerId, contentVersion: row.contentVersion, expectedVersion: row.version,
    occupationId: row.occupationId, requestId, evidence };
  if (action === 'respondOffline') {
    if (row.issueSeq == null) return '无权办理或状态已变化，请刷新详情';
    const decision = form.decision;
    if (row.withdrawalPending && decision !== 'REJECT') return '撤回待核实期间只能据实登记拒绝';
    if (decision !== 'ACCEPT' && decision !== 'REJECT') return '请选择本人答复';
    const time = form.respondedAt.trim();
    const stamp = Date.parse(time.replace(' ', 'T') + '+08:00');
    if (!Number.isFinite(stamp) || beijing(stamp) !== time) return '请填写有效的北京时间，例如 2026-03-20 09:30:00';
    if (!row.issuedAt || !Number.isFinite(Date.parse(row.issuedAt)) || stamp < Date.parse(row.issuedAt) || stamp > now)
      return '请核对答复时间，须在发放后且不晚于当前时间';
    return { action, body: { ...common, issueSeq: row.issueSeq, decision, respondedAt: new Date(stamp).toISOString() } };
  }
  if (action === 'confirmArrival' && row.onboardingId) {
    const actualDate = form.actualDate;
    if (!actualDate || !Number.isFinite(Date.parse(actualDate)) || new Date(actualDate).toISOString().slice(0, 10) !== actualDate ||
      actualDate > beijing(now).slice(0, 10)) return '请填写真实到岗日，不能晚于今天';
    return { action, body: { ...common, onboardingId: row.onboardingId, actualDate } };
  }
  if (action === 'confirmRelease' && row.responseId) {
    if (!form.revoked) return '请先核实撤销完成';
    return { action, body: { ...common, responseId: row.responseId, revoked: true } };
  }
  if (action === 'reassign' && row.handlerAssignmentId && row.responseId) {
    const newEmployeeId = Number(form.employee);
    if (!/^[1-9]\d*$/.test(form.employee.trim()) || !Number.isSafeInteger(newEmployeeId) || newEmployeeId === row.handlerEmployeeId)
      return '请填写另一位接手人的有效员工编号';
    return { action, body: { ...common, responseId: row.responseId, previousAssignmentId: row.handlerAssignmentId, newEmployeeId } };
  }
  return '办理信息不完整，请刷新详情';
}
