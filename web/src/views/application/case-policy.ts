import type { BoardAccess } from './board-policy';
import type { BoardCard, Precision } from '/@/types/application/application-types';
import type { CorrectionMetric, CaseType, CorrectionQuery, CorrectionPreview, CaseSide, CaseTarget, CaseDetail, CaseCreate, CaseDecision, Decision, CaseMaterial } from '/@/types/application/case-types';

export const caseLabels = { PENDING: '待核实', VERIFIED: '已核实', REJECTED: '已拒绝', REVOKED: '已撤销', EXPIRED: '已过期', ACCEPTED: '已受理', CORRECTED: '已更正' };
export const decisions = { VERIFY: '核实意向', ACCEPT_NEW: '独立受理', ACCEPT_EXISTING: '关联同次提交', REJECT: '拒绝', REVOKE: '撤销', EXPIRE: '登记过期', CORRECT_NEW: '新建替代应聘', CORRECT_EXISTING: '关联同次提交' };

export function caseAccess(access: BoardAccess, has: (key: string) => boolean) {
  if (!access.cases || !has('application:board') || !has('application:caseRead')) return;
  return {
    openingId: access.openingId,
    correct: access.cases.correct && has('application:correct'),
    adjust: access.cases.adjust && has('application:metricAdjust'),
    create: access.cases.create && has('application:caseCreate'),
    decide: access.cases.decide && has('application:caseDecision'),
    register: access.cases.register && has('application:register'),
    contact: access.cases.contact && has('application:query'),
  };
}
export type CaseAccess = NonNullable<ReturnType<typeof caseAccess>>;

const id = (value?: number): value is number => !!value && Number.isSafeInteger(value) && value > 0;
const evidence = (value: string) => value.length <= 120 && /^[\p{L}\p{Nd}][\p{L}\p{Nd}._-]*$/u.test(value);

export function caseSource(access: CaseAccess | undefined, row: BoardCard) {
  if (!access?.create || row.closedPeriod || row.openingId !== access.openingId || !id(row.applicationId) || !id(row.version) ||
    !row.allowedActions?.includes('APPLICATION_CASE_CREATE')) return;
  return { sourceApplicationId: row.applicationId, sourceVersion: row.version };
}

export function proposal(access: CaseAccess, row: BoardCard, target: CaseTarget | undefined,
  ref: string, requestId: string, caseType: CaseType = 'TRANSFER', reason = ''): CaseCreate | string {
  const source = caseSource(access, row);
  if (!source || !target || !id(target.openingId) || target.openingId === access.openingId || !id(target.version))
    return '请选择获准办理的其他职位';
  const evidenceRef = ref.trim();
  if (!evidence(evidenceRef)) return '请核对提议依据编号';
  const correctionReason = reason.trim();
  if (caseType === 'CORRECTION' && (!correctionReason || correctionReason.length > 200)) return '请填写更正原因，最多 200 字';
  return { ...source, targetOpeningId: target.openingId, targetOpeningVersion: target.version,
    caseType, evidenceRef, requestId, ...(caseType === 'CORRECTION' && { correctionReason }) };
}

export function inScope(access: CaseAccess, side: CaseSide, row: CaseDetail) {
  return (row.caseType === 'TRANSFER' || row.caseType === 'CORRECTION') && id(row.caseId) && id(row.version) &&
    (side === 'SOURCE' ? id(row.sourceApplicationId) && row.targetApplicationId == null && row.targetOpeningId == null &&
      !row.existing?.length : side === 'TARGET' && row.targetOpeningId === access.openingId && row.sourceApplicationId == null);
}

export function options(access: CaseAccess, side: CaseSide, row: CaseDetail, now = Date.now()) {
  if (!access.decide || !inScope(access, side, row) || !id(row.sourceVersion) || !id(row.targetOpeningVersion) ||
    !['PENDING', 'VERIFIED'].includes(row.status)) return [];
  const expired = !!row.expiresAt && Date.parse(row.expiresAt) <= now;
  if (row.expiresAt && !Number.isFinite(Date.parse(row.expiresAt))) return [];
  return (row.allowedDecisions ?? []).filter(decision => {
    if (expired) return side === 'TARGET' && decision === 'EXPIRE';
    if (side === 'SOURCE') return decision === 'REVOKE';
    if (decision === 'VERIFY' || decision === 'REJECT') return true;
    if (row.status !== 'VERIFIED') return false;
    if (row.caseType === 'CORRECTION') {
      if (!access.correct || !access.adjust || row.createdByMe !== false) return false;
      return decision === 'CORRECT_NEW' ? access.register && !row.existing?.length : decision === 'CORRECT_EXISTING' && !!row.existing?.length;
    }
    if (decision === 'ACCEPT_NEW') return access.register;
    return decision === 'ACCEPT_EXISTING' && !!row.existing?.length;
  });
}

export interface CaseDraft {
  decision?: Decision;
  evidenceRef: string;
  intentScope?: 'TARGET_APPLICATION';
  intentDate?: string;
  precision: Precision;
  time?: string;
  expires?: string;
  sameSubmission?: boolean;
  independent?: boolean;
  targetApplicationId?: number;
}

export function localTime(value: string) {
  const time = Date.parse(value.replace(' ', 'T') + '+08:00');
  if (Number.isFinite(time) && new Date(time + 28800000).toISOString().slice(0, 19).replace('T', ' ') === value)
    return new Date(time).toISOString();
}

export function decisionBody(access: CaseAccess, side: CaseSide, row: CaseDetail, draft: CaseDraft, requestId: string,
  material?: CaseMaterial, now = Date.now()): CaseDecision | string {
  const { decision } = draft;
  if (!decision || !options(access, side, row, now).includes(decision)) return '请选择当前可用的办理方式，若意向已过期请刷新';
  if (decision === 'CORRECT_NEW' || decision === 'CORRECT_EXISTING') return '请先预览更正影响';
  const evidenceRef = draft.evidenceRef.trim();
  if (!evidence(evidenceRef)) return '请核对办理依据编号';
  const key = { openingId: access.openingId, side, caseId: row.caseId, expectedVersion: row.version,
    sourceVersion: row.sourceVersion, targetOpeningVersion: row.targetOpeningVersion, decision, requestId, evidenceRef };
  if (decision === 'VERIFY') {
    const { intentScope, intentDate, precision, time, expires } = draft;
    if (intentScope !== 'TARGET_APPLICATION') return '请确认本人仅授权本岗应聘';
    const instant = localTime(intentDate + ' ' + (precision === 'DATE' ? '00:00:00' : time));
    if (!instant || Date.parse(instant) > now) return '请核对意向日期和时间，不得晚于当前北京时间';
    const expiresAt = expires ? localTime(expires) : undefined;
    if (expires && (!expiresAt || Date.parse(expiresAt) <= now)) return '授权期限须晚于当前时间';
    return { ...key, intentScope, intentDate, precision, ...(precision === 'INSTANT' && { intentAt: instant }),
      ...(expiresAt && { expiresAt }) };
  }
  if (decision === 'ACCEPT_EXISTING') {
    const existing = row.existing?.find(item => item.applicationId === draft.targetApplicationId);
    if (!existing || !id(existing.applicationId) || !id(existing.version)) return '请选择已核实为同次提交的应聘';
    return { ...key, targetApplicationId: existing.applicationId, targetVersion: existing.version };
  }
  if (decision === 'ACCEPT_NEW') {
    if (!material || (material.assetId && !access.contact)) return '请核对目标职位的独立材料';
    if (row.existing?.length && !draft.independent) return '请先核实这是一次独立的新申请';
    return { ...key, material, ...(row.existing?.length && { independent: true }) };
  }
  return key;
}

export function correctionQuery(access: CaseAccess, side: CaseSide, row: CaseDetail, draft: CaseDraft): CorrectionQuery | string {
  const { decision } = draft;
  if ((decision !== 'CORRECT_NEW' && decision !== 'CORRECT_EXISTING') || !options(access, side, row).includes(decision))
    return '更正范围已变化，请重新核对';
  const key = { openingId: access.openingId, side, caseId: row.caseId, expectedVersion: row.version,
    sourceVersion: row.sourceVersion, targetOpeningVersion: row.targetOpeningVersion, decision };
  if (decision === 'CORRECT_NEW') return key;
  if (!draft.sameSubmission) return '请先核实为同次提交，无法确认时保留待核实';
  const existing = row.existing?.find(item => item.applicationId === draft.targetApplicationId);
  if (!existing || !id(existing.applicationId) || !id(existing.version)) return '请选择已核实为同次提交的应聘';
  return { ...key, targetApplicationId: existing.applicationId, targetVersion: existing.version };
}

export const impactTypes: Record<string, string> = {
  INTERVIEW: '面试', EVALUATION: '面试评价', OFFER: '录用', PAUSE: '暂停',
};
export const impactStatuses: Record<string, string> = {
  ACTIVE: '生效中', PAUSED: '暂停中', OPEN: '进行中', ENDED: '已结束', COMPLETED: '已完成', SCHEDULED: '已预约',
  PRESENT: '已出席', SUBMITTED: '已提交', WAIVED: '缺评已豁免', CANCELLED: '已取消', ATTENDED: '已出席', ABSENT: '缺席', PENDING: '待核实',
  DRAFT: '草稿', ISSUED: '已发放', ACCEPTED: '已接受', REJECTED: '已拒绝', ARRIVED: '已到岗',
  RELEASED: '已释放', PENDING_RELEASE: '待核实释放', PENDING_ARRIVAL: '待入职',
};

export function correctionSummary(rows: CorrectionMetric[], preview = false) {
  const first = rows[0];
  if (!first || rows.some(item => item.correctionCount !== first.correctionCount || item.correctionMonth !== first.correctionMonth))
    return '更正次数和归属月份待核实';
  if (first.correctionCount === 0 && !preview) return '截至查询时点，本次更正尚未生效，计 0 次。';
  if (first.correctionCount !== 1 || !first.correctionMonth) return '更正次数和归属月份待核实';
  return (preview ? '预计更正归属月' : '更正归属月') + ' ' + first.correctionMonth + ' · 本事项计 1 次，替代应聘不计新增投递。';
}

export function canReviewMetrics(access: CaseAccess, side: CaseSide, row: CaseDetail) {
  return inScope(access, side, row) && row.caseType === 'CORRECTION' && row.status === 'CORRECTED' &&
    side === 'TARGET' && row.canMetrics === true && access.adjust;
}

export interface Reviewed { query: CorrectionQuery; result: CorrectionPreview }

export function correctionBody(access: CaseAccess, side: CaseSide, row: CaseDetail, draft: CaseDraft,
  requestId: string, reviewed: Reviewed, material?: CaseMaterial): CaseDecision | string {
  const query = correctionQuery(access, side, row, draft);
  if (typeof query === 'string') return query;
  const { result } = reviewed;
  if (!result.previewDigest || result.blockers?.length !== 0 || !Array.isArray(result.impacts) ||
    !Array.isArray(result.metrics) || !result.metrics.length || JSON.stringify(query) !== JSON.stringify(reviewed.query))
    return '请先解除阻断并重新预览本次更正';
  const evidenceRef = draft.evidenceRef.trim();
  if (!evidence(evidenceRef)) return '请核对本次更正依据编号';
  const key = { ...query, previewDigest: result.previewDigest, evidenceRef, requestId };
  if (query.decision === 'CORRECT_EXISTING') return key;
  if (!material || (material.assetId && !access.contact)) return '请核对替代应聘的独立材料';
  return { ...key, material };
}
