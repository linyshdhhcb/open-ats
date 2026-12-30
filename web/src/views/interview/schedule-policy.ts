import type { BoardCard } from '/@/types/application/application-types';
import type { ScheduleInterview } from '/@/types/interview/interview-types';

export interface ScheduleDraft {
  startLocal: string;
  endLocal: string;
  startOffset: string;
  endOffset: string;
  zoneId: string;
  location: string;
}

function zoneFormat(zoneId: string) {
  return new Intl.DateTimeFormat('sv-SE', {
    timeZone: zoneId, dateStyle: 'short', timeStyle: 'medium', hourCycle: 'h23',
  });
}

export function displaySlotTime(instant: string, zoneId: string, locale: string) {
  const formatter = new Intl.DateTimeFormat(locale.replace('_', '-'), {
    timeZone: zoneId, timeZoneName: 'shortOffset', year: 'numeric', month: 'numeric', day: 'numeric',
    hour: 'numeric', minute: '2-digit', second: '2-digit',
  });
  return formatter.formatToParts(new Date(instant))
    .map(part => part.type === 'timeZoneName' ? ` ${part.value} ` : part.value)
    .join('').replace(/ +/g, ' ').trim();
}

export function localTime(instant: string, zoneId: string) {
  try {
    return zoneFormat(zoneId).format(new Date(instant));
  } catch {
    return instant;
  }
}

// Round-trip both sides of a potential clock change. Never let Date silently move a skipped local hour.
function resolveLocal(local: string, offset: string, format: Intl.DateTimeFormat) {
  const stamp = Date.parse(local + 'Z');
  if (!Number.isFinite(stamp) || new Date(stamp).toISOString().slice(0, 19) !== local) return '请按示例填写有效日期和时间';
  const wall = (instant: number) => format.format(instant).replace(' ', 'T');
  const offsets = new Set<number>();
  for (const delta of [-86400000, 0, 86400000]) {
    const sample = stamp + delta;
    offsets.add(Date.parse(wall(sample) + 'Z') - sample);
  }
  const matches = [...offsets].map(diff => stamp - diff).filter(time => wall(time) === local);
  if (!matches.length) return '在该时区不存在，请避开夏令时跳过的时刻';
  if (!offset) return matches.length === 1 ? matches[0] : '在该时区出现两次，请指定 UTC 偏移';
  const exact = Date.parse(local + offset);
  if (!/^[+-]\d{2}:[0-5]\d$/.test(offset) || !matches.includes(exact)) return '与 UTC 偏移不匹配';
  return exact;
}

export function scheduleBody(draft: ScheduleDraft, row: BoardCard, openingId: number,
  interviewerEmployeeId: number, requestId: string): ScheduleInterview | string {
  const eligible = !row.closedPeriod && !row.paused && row.eligibleFor === 'SCHEDULE' && Number.isSafeInteger(row.flowVersion) && row.flowVersion > 0 &&
    (row.flowVersion !== 1 || row.stage === 'INTERVIEW');
  if (!eligible || row.openingId !== openingId || !row.visitId ||
    ![row.applicationId, row.version, row.visitId].every(n => Number.isSafeInteger(n) && n > 0)) return '请选择本职位可约面的应聘';
  const location = draft.location.trim();
  if (!location || location.length > 120) return '请填写面试地点，最多 120 字';
  const zoneId = draft.zoneId.trim();
  let format: Intl.DateTimeFormat;
  try {
    format = zoneFormat(zoneId);
  } catch {
    return '请填写有效时区，例如 Asia/Shanghai';
  }
  const startLocal = draft.startLocal.trim().replace(' ', 'T');
  const endLocal = draft.endLocal.trim().replace(' ', 'T');
  const startOffset = draft.startOffset.trim();
  const endOffset = draft.endOffset.trim();
  const start = resolveLocal(startLocal, startOffset, format);
  if (typeof start === 'string') return '开始时间' + start;
  const end = resolveLocal(endLocal, endOffset, format);
  if (typeof end === 'string') return '结束时间' + end;
  if (end <= start) return '结束时刻须晚于开始时刻';
  return {
    flowVersion: row.flowVersion, visitId: row.visitId,
    applicationId: row.applicationId, expectedVersion: row.version, interviewerEmployeeId,
    startLocal, endLocal, zoneId, location, requestId,
    ...(startOffset && { startOffset }), ...(endOffset && { endOffset }),
  };
}
