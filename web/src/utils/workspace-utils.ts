import type { WorkItem, WorkAction, WorkKind, WorkScope } from '/@/types/workspace/workspace-types';
import type { MessageItem } from '/@/types/notification/message-types';

export const workLabels: Record<WorkKind, string> = {
  SCREENING: '简历筛选', SUPPLEMENT: '补件跟进', INTERVIEW: '面试安排',
  REVIEW: '面试评价', OFFER: '录用办理', ARRIVAL: '到岗确认', PRIVACY: '隐私请求',
};

const workPaths: Record<WorkKind, string> = {
  SCREENING: '/application', SUPPLEMENT: '/application', INTERVIEW: '/interview',
  REVIEW: '/interview', OFFER: '/offer', ARRIVAL: '/offer', PRIVACY: '/home',
};

// The URL carries only the lookup key. Each destination rechecks access before resolving the business IDs.
export function workLocation(item: WorkItem) {
  const readOnlyInterview = item.interviewId && (item.kind === 'INTERVIEW' || item.kind === 'REVIEW');
  if (!(item.canAct || readOnlyInterview) || !item.itemKey || !Object.hasOwn(workPaths, item.kind)) return;
  return { path: workPaths[item.kind], query: { work: item.itemKey, company: String(item.companyId) } };
}

export function workMessageKey(row: MessageItem) {
  if (row.messageType !== 1 || !row.dataId || !row.workCompanyId || !Number.isSafeInteger(row.workCompanyId) || row.workCompanyId < 1) return;
  return { companyId: row.workCompanyId, itemKey: row.dataId };
}

export function workDay(instant: string) {
  return new Date(instant).toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' });
}

export function workRange(range?: [string, string]) {
  if (!range?.length) return {};
  const from = new Date(range[0] + 'T00:00:00+08:00');
  const end = new Date(range[1] + 'T00:00:00+08:00');
  end.setUTCDate(end.getUTCDate() + 1);
  return { from: from.toISOString(), to: end.toISOString() };
}

export function workAgenda(items: WorkItem[]) {
  const days = new Map<string, WorkItem[]>();
  for (const item of items) {
    const instant = item.scheduledAt || item.dueAt;
    if (!instant) continue;
    const day = workDay(instant);
    const entries = days.get(day) ?? [];
    entries.push(item);
    days.set(day, entries);
  }
  return days;
}

export function canManage(item: WorkItem, action: WorkAction, scope: WorkScope, actor: number, permitted: boolean) {
  if (!permitted || scope !== 'TEAM' || !actor || !item.ownerId || actor === item.ownerId || item.status === 'DONE') return false;
  return action === 'remind' ? item.canRemind === true : item.canSetDeadline === true;
}

export function beijingMinute(instant: string) {
  return new Date(Date.parse(instant) + 8 * 3600000).toISOString().slice(0, 16).replace('T', ' ');
}

// Internal deadlines use Beijing wall time even when the browser runs in another time zone.
export function deadlineInstant(value?: string, now = Date.now()) {
  if (!value || !/^\d{4}-\d\d-\d\d (?:09|1[0-8]):[0-5]\d$/.test(value)) return;
  const date = new Date(value.replace(' ', 'T') + ':00+08:00');
  if (!(date.getTime() > now) || beijingMinute(date.toISOString()) !== value) return;
  if ([0, 6].includes(date.getUTCDay()) || value.slice(11) > '18:00') return;
  return date.toISOString();
}
