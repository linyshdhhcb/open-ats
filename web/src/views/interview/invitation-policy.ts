import type { Interview } from '/@/types/interview/interview-types';
import type { InvitationPreview, InvitationRow, InvitationState, InvitationSubmit, Exclusion } from '/@/types/interview/invitation-types';

export const invitationStatus: Record<InvitationState, string> = {
  READY: '可发送', EXCLUDED: '已排除', QUEUED: '待发送', CLAIMED: '准备发送', SENDING: '发送中',
  BOUNCED: '已退信，请线下核实联系渠道', ACCEPTED: '邮件服务已受理', DELIVERED: '已送达', FAILED: '明确未受理', UNKNOWN: '结果未知，需人工核对', INVALID: '已失效',
};
export const exclusionReason: Record<Exclusion, string> = {
  UNAVAILABLE: '对象不可用', CHANGED: '安排或授权已变更',
  NOT_BOOKABLE: '当前不可预约', NO_CONTACT: '缺少有效的面试邮件授权',
};

export function eligibleMeeting(row: Interview) {
  return row.canManage && row.currentVisit && row.attendance === 'INVITED';
}

/** Multiple participants have separate agenda rows but share one invitation. */
export function changeMeetings(selected: number[], rows: Interview[], checked: boolean) {
  const ids = new Set(selected);
  for (const row of rows) {
    if (!eligibleMeeting(row)) continue;
    if (checked) ids.add(row.interviewId);
    else ids.delete(row.interviewId);
  }
  return ids.size > 100 ? undefined : [...ids];
}

export function prepareInvitations(companyId: number, ids: number[], preview: InvitationPreview, requestId: string): InvitationSubmit | undefined {
  if (!ids.length || ids.length > 100 || new Set(ids).size !== ids.length || preview.items.length !== ids.length ||
    !preview.templateVersion || !preview.items.some(item => item.snapshot && !item.exclusion)) return;
  const items: InvitationSubmit['items'] = [];
  for (const [index, interviewId] of ids.entries()) {
    const row = preview.items[index];
    // A redacted, excluded row preserves input order only. Never replace its ID with another preview row.
    if (row.interviewId != null && row.interviewId !== interviewId) return;
    if (!row.exclusion && (!row.snapshot || row.interviewId !== interviewId)) return;
    items.push(row.exclusion ? { interviewId } : { interviewId, snapshot: row.snapshot });
  }
  return { companyId, requestId, templateVersion: preview.templateVersion, items };
}

export function retryKey(row: InvitationRow) {
  if (!row.canRetry || row.status !== 'FAILED' || !row.itemId || !row.attempt || row.exclusion) return;
  return { itemId: row.itemId, attempt: row.attempt };
}
