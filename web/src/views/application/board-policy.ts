import type { Pause, Resume, StageAction, Withdraw, IntentEvidence, Eliminate, Reactivate, ActionPreview, VisitKey, ReturnStage, AdvanceApplication, AdvanceTarget, BoardCard, BoardFlow } from '/@/types/application/application-types';
import type { Assignment, RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { Opening } from '/@/types/opening/opening-types';

export interface BoardAccess {
  openingId: number;
  cases?: { correct: boolean; adjust: boolean; create: boolean; decide: boolean; register: boolean; contact: boolean };
  advance: boolean;
  returnStage?: boolean;
  eliminate?: boolean;
  reactivate?: boolean;
  pause?: boolean;
  resume?: boolean;
  handlerAssignmentId?: number;
  withdraw?: boolean;
  detail: boolean;
  contact: boolean;
}

export function boardGrants(company: RecruitingCompany, employeeId: number) {
  return company.assignments.filter(grant =>
    grant.employeeId === employeeId && grant.companyId === company.companyId &&
    grant.roleCode === 'R04' && grant.status === 'ACTIVE' &&
    (grant.validUntil == null || Date.parse(grant.validUntil) > Date.now()) &&
    (grant.departmentId == null || company.departmentIds.includes(grant.departmentId)) &&
    grant.actions.includes('OPENING_READ') && grant.actions.includes('APPLICATION_READ')
  );
}

export function ownerBoard(company: RecruitingCompany, employeeId: number, opening: Opening,
  query: boolean, advance: boolean, returnStage = false, eliminate = false, reactivate = false, withdraw = false, pause = false, resume = false): BoardAccess | undefined {
  if (company.companyId !== opening.companyId || opening.ownerEmployeeId !== employeeId ||
    !company.departmentIds.includes(opening.departmentId)) return;
  const grant = boardGrants(company, employeeId).find(item => (!opening.confidential || item.actions.includes('OPENING_CONFIDENTIAL_READ')) &&
    item.assignmentId === opening.ownerAssignmentId &&
    (item.departmentId == null || item.departmentId === opening.departmentId));
  if (!grant) return;
  const detail = query && grant.actions.includes('RESUME_READ');
  return {
    openingId: opening.openingId, detail, contact: detail && grant.fields.includes('CONTACT'),
    ...(grant.actions.includes('APPLICATION_CASE_READ') && { cases: {
      correct: grant.actions.includes('APPLICATION_CORRECT'),
      adjust: grant.actions.includes('APPLICATION_METRIC_ADJUST'),
      create: grant.actions.includes('APPLICATION_CASE_CREATE'),
      decide: grant.actions.includes('APPLICATION_CASE_DECISION'),
      register: grant.actions.includes('APPLICATION_REGISTER') && opening.intakeStatus === 'ACCEPTING',
      contact: detail && grant.fields.includes('CONTACT'),
    } }),
    advance: advance && grant.actions.includes('APPLICATION_ADVANCE'),
    ...(pause && grant.actions.includes('APPLICATION_PAUSE') && { pause: true, handlerAssignmentId: grant.assignmentId }),
    ...(resume && grant.actions.includes('APPLICATION_RESUME') && { resume: true }),
    ...(withdraw && grant.actions.includes('APPLICATION_WITHDRAW') && { withdraw: true }),
    ...(eliminate && grant.actions.includes('APPLICATION_ELIMINATE') && { eliminate: true }),
    ...(reactivate && grant.actions.includes('APPLICATION_REACTIVATE') && { reactivate: true }),
    ...(returnStage && grant.actions.includes('APPLICATION_RETURN_STAGE') && { returnStage: true }),
  };
}

// Only the server knows which applications were shared with this employee.
export function sharedBoard(openingId: number, grants: Assignment[], query: boolean): BoardAccess | undefined {
  if (!grants.length || !Number.isSafeInteger(openingId) || openingId < 1) return;
  return { openingId, advance: false, contact: false, detail: query && grants.some(g => g.actions.includes('RESUME_READ')) };
}

export function validFlows(rows: BoardFlow[]) {
  return new Set(rows.map(row => row.flowVersion)).size === rows.length &&
    rows.every(row => Number.isSafeInteger(row.flowVersion) && row.flowVersion > 0 &&
      row.nodes.length > 0 && row.nodes.filter(node => node.key !== 'ELIMINATED' && node.key !== 'WITHDRAWN' && node.key !== 'CORRECTED').length <= 64 &&
      new Set(row.nodes.map(node => node.key)).size === row.nodes.length &&
      row.nodes.every(node => /^[A-Z][A-Z0-9_]{0,23}$/.test(node.key) && node.label.trim()));
}

const reserved = ['WAIT_RESPONSE', 'PENDING_ARRIVAL', 'ARRIVED', 'REJECTED', 'ELIMINATED', 'WITHDRAWN', 'CORRECTED'];

export function availableTargets(access: BoardAccess, row: BoardCard, withWaiver = false): AdvanceTarget[] {
  if (row.closedPeriod || row.paused || row.withdrawalPending || !access.advance || access.openingId !== row.openingId) return [];
  if (withWaiver ? !row.missingReviews?.length : row.canAdvance !== true) return [];
  const targetList = withWaiver ? row.waiverTargets : row.targets;
  if (!withWaiver && row.flowVersion === undefined && row.targets === undefined && row.stage === 'SCREENING') {
    return [{ targetStage: 'INTERVIEW', label: '面试', reasonRequired: false, reasons: [] }];
  }
  if (!Number.isSafeInteger(row.flowVersion) || row.flowVersion < 1 || !row.visitId ||
    !Number.isSafeInteger(row.visitId) || row.visitId < 1 || !Array.isArray(targetList)) return [];
  return targetList.filter(target => target.targetStage !== row.stage &&
    /^[A-Z][A-Z0-9_]{0,23}$/.test(target.targetStage) && Array.isArray(target.reasons) &&
    !reserved.includes(target.targetStage));
}

export function stageFailure(error: unknown): 'denied' | 'conflict' | 'retry' {
  const response = error as { data?: { code?: number }; response?: { status?: number } };
  if (response?.data?.code === 30005 || response?.response?.status === 403) return 'denied';
  return typeof response?.data?.code === 'number' ? 'conflict' : 'retry';
}

export function cancelStage(unknownResult: boolean, previewReady = true) {
  return unknownResult || !previewReady ? 'conflict' : 'close';
}

export function returnKey(access: BoardAccess, row: BoardCard): VisitKey | undefined {
  if (row.closedPeriod || row.paused || row.withdrawalPending || reserved.includes(row.stage) || !access.returnStage || access.openingId !== row.openingId || !row.allowedActions?.includes('APPLICATION_RETURN_STAGE') ||
    !row.visitId || ![row.applicationId, row.version, row.flowVersion, row.visitId].every(n => Number.isSafeInteger(n) && n > 0))
    return;
  return { applicationId: row.applicationId, expectedVersion: row.version, flowVersion: row.flowVersion, visitId: row.visitId };
}

export function returnBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, targetStage: string,
  reasonCode: string, reason: string, requestId: string): ReturnStage | string {
  const key = returnKey(access, row);
  if (!key || preview.allowed !== true || preview.blockers.length) return '当前不能退回，请重新核对影响';
  const target = preview.targets.find(item => item.targetStage === targetStage);
  if (!target || targetStage === row.stage || !/^[A-Z][A-Z0-9_]{0,23}$/.test(targetStage) ||
    reserved.includes(targetStage)) return '请选择有效的退回阶段';
  const option = target.reasons.find(item => item.code === reasonCode);
  if (!option) return '请选择该路径允许的退回原因';
  const text = reason.trim();
  if (text.length > 200 || (option.needsNote && !text)) return '请核对补充说明，最多 200 字';
  return { ...key, targetStage, reasonCode, ...(text && { reason: text }), requestId };
}

export const actionLabels = { RETURN: '退回', ELIMINATE: '淘汰', REACTIVATE: '激活', WITHDRAW: '撤回', PAUSE: '暂停', RESUME: '恢复' };
export const actionMenus = { RETURN: 'application:returnStage', ELIMINATE: 'application:eliminate', REACTIVATE: 'application:reactivate', WITHDRAW: 'application:withdraw', PAUSE: 'application:pause', RESUME: 'application:resume' };

export function actionKey(access: BoardAccess, row: BoardCard, action: StageAction): VisitKey | undefined {
  if (row.closedPeriod && !['ELIMINATE', 'RESUME', 'WITHDRAW'].includes(action)) return;
  if (action === 'RETURN') return returnKey(access, row);
  if (row.withdrawalPending || access.openingId !== row.openingId || !row.allowedActions?.includes('APPLICATION_' + action)) return;
  const visitId = action === 'REACTIVATE' ? row.terminalVisitId : row.visitId;
  if (!visitId || ![row.applicationId, row.version, row.flowVersion, visitId].every(n => Number.isSafeInteger(n) && n > 0))
    return;
  if (row.paused && action !== 'RESUME' && action !== 'WITHDRAW') return;
  if (action === 'PAUSE') {
    if (!access.pause || row.paused !== false || row.pauseId != null || reserved.includes(row.stage)) return;
  } else if (action === 'RESUME') {
    if (!access.resume || !row.paused || row.needsReassignment || !row.pauseId || row.pauseId < 1 ||
      !Number.isSafeInteger(row.pauseId) || reserved.includes(row.stage)) return;
  } else if (action === 'REACTIVATE') {
    if (!access.reactivate || row.stage !== 'ELIMINATED' || row.visitId != null) return;
  } else if (action === 'WITHDRAW') {
    if (!access.withdraw || ['ARRIVED', 'REJECTED', 'ELIMINATED', 'WITHDRAWN', 'CORRECTED'].includes(row.stage)) return;
  } else if (action !== 'ELIMINATE' || !access.eliminate || reserved.includes(row.stage)) return;
  return { applicationId: row.applicationId, expectedVersion: row.version, flowVersion: row.flowVersion, visitId };
}

export function eliminateBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, reasonCode: string,
  requestId: string, reason = ''): Eliminate | string {
  const key = actionKey(access, row, 'ELIMINATE');
  if (!key || preview.allowed !== true || preview.blockers.length) return '当前不能淘汰，请重新核对影响';
  const option = preview.reasons.find(item => item.code === reasonCode);
  if (!reasonCode || !option) return '请选择可用的淘汰原因';
  const text = reason.trim();
  if (text.length > 200 || (option.needsNote && !text)) return '请核对补充说明，最多 200 字';
  return { ...key, reasonCode, requestId, ...(text && { reason: text }) };
}

function validRef(value: string) {
  return value.length <= 120 && /^[\p{L}\p{Nd}][\p{L}\p{Nd}._-]*$/u.test(value);
}

export function reviewToday(now = Date.now()) {
  return new Date(now + 8 * 3600000).toISOString().slice(0, 10);
}

export function pauseBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, reasonCode: string,
  note: string, condition: string, reviewDate: string, confirmed: number[], requestId: string): Pause | string {
  const key = actionKey(access, row, 'PAUSE');
  const { handlerAssignmentId, dispositions } = preview;
  if (!key || preview.allowed !== true || preview.blockers.length || !handlerAssignmentId ||
    handlerAssignmentId !== access.handlerAssignmentId || !Array.isArray(dispositions)) return '请重新核对暂停影响及跟进人';
  const option = preview.reasons.find(item => item.code === reasonCode);
  if (!option) return '请选择暂停原因';
  const reasonNote = note.trim();
  if ((option.needsNote && !reasonNote) || reasonNote.length > 200) return '请核对补充说明，最多 200 字';
  const resumeCondition = condition.trim();
  if (!resumeCondition || resumeCondition.length > 200) return '请填写恢复条件，最多 200 字';
  const date = Date.parse(reviewDate);
  if (!Number.isFinite(date) || new Date(date).toISOString().slice(0, 10) !== reviewDate ||
    reviewDate < reviewToday()) return '请选择今天或以后的复核日期（北京）';
  if (!dispositions.every((item, index) => confirmed.includes(index) &&
    [item.id, item.version].every(v => Number.isSafeInteger(v) && v > 0) &&
    ((item.type === 'INTERVIEW' && item.decision === 'KEEP') || (item.type === 'DRAFT' && item.decision === 'INVALIDATE'))))
    return '请逐项核对并确认面试和草稿处理方式';
  return { ...key, handlerAssignmentId, reasonCode, ...(reasonNote && { reasonNote }), resumeCondition,
    reviewDate, requestId, dispositions: dispositions.map(({ type, id, version, decision, handlerAssignmentId }) =>
      ({ type, id, version, decision, handlerAssignmentId })) };
}

export function resumeBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, evidence: string, requestId: string): Resume | string {
  const key = actionKey(access, row, 'RESUME');
  if (!key || preview.allowed !== true || preview.blockers.length || !row.pauseId || row.pauseId !== preview.pauseId)
    return '请重新核对当前暂停记录';
  const evidenceRef = evidence.trim();
  if (!validRef(evidenceRef)) return '请填写有效的恢复依据编号，以字母或数字开头，最多 120 字';
  return { ...key, pauseId: row.pauseId, evidenceRef, requestId };
}

export function intentEvidence(input: string, verified: string, now = Date.now()): IntentEvidence | string {
  const evidenceRef = input.trim();
  if (!validRef(evidenceRef))
    return '请填写 1 至 120 字的依据编号，以字母或数字开头，仅可附加点、下划线和短横线';
  const local = verified.trim();
  const time = Date.parse(local.replace(' ', 'T') + '+08:00');
  if (!Number.isFinite(time) || time > now ||
    new Date(time + 8 * 3600000).toISOString().slice(0, 19).replace('T', ' ') !== local)
    return '请填写有效的北京时间，核实时间不能晚于当前时间';
  return { evidenceRef, verifiedAt: new Date(time).toISOString() };
}

export function withdrawBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, reason: string,
  evidence: string, verified: string, requestId: string): Withdraw | string {
  const key = actionKey(access, row, 'WITHDRAW');
  const commitment = row.stage === 'WAIT_RESPONSE' || row.stage === 'PENDING_ARRIVAL';
  if (!key || preview.allowed !== true || preview.blockers.length || preview.withdrawalPending !== commitment ||
    !preview.reasons.some(item => item.code === 'WITHDRAW')) return '当前无法登记撤回，请重新核对影响';
  const text = reason.trim();
  if (commitment && text) return '承诺待核实时仅登记本人意向依据和核实时间';
  if (text.length > 200) return '补充说明最多 200 字';
  const proof = intentEvidence(evidence, verified);
  if (typeof proof === 'string') return proof;
  return { ...key, ...proof, reasonCode: 'WITHDRAW', ...(text && { reason: text }), requestId };
}

export function reactivateBody(access: BoardAccess, row: BoardCard, preview: ActionPreview, targetStage: string,
  evidence: string, verified: string, requestId: string): Reactivate | string {
  const key = actionKey(access, row, 'REACTIVATE');
  if (!key || preview.allowed !== true || preview.blockers.length) return '当前不能激活，请重新核对影响';
  if (reserved.includes(targetStage) || !preview.targets.some(target => target.targetStage === targetStage))
    return '请选择本版允许恢复的目标阶段';
  const proof = intentEvidence(evidence, verified);
  if (typeof proof === 'string') return proof;
  return { ...key, targetStage, ...proof, requestId };
}

export function canAdvance(access: BoardAccess, row: BoardCard) {
  return availableTargets(access, row).length > 0 || availableTargets(access, row, true).length > 0;
}

export function advanceBody(access: BoardAccess, row: BoardCard, reason: string, requestId: string,
  targetStage?: string, reasonCode?: string, waiverReasons?: Readonly<Record<number, string>>): AdvanceApplication | undefined {
  const choices = availableTargets(access, row, waiverReasons !== undefined);
  const target = choices.find(t => t.targetStage === targetStage) ?? (!targetStage && choices.length === 1 ? choices[0] : undefined);
  if (!target || reason.trim().length > 200) return;
  const reviewWaivers = waiverReasons && row.missingReviews?.map(({ participationId, version }) => ({
    participationId, version, reason: waiverReasons[participationId]?.trim() || '',
  }));
  if (waiverReasons && (!reviewWaivers?.length || reviewWaivers.some(item => !item.reason || item.reason.length > 200))) return;
  const option = target.reasons.find(r => r.code === reasonCode);
  if (((target.reasonRequired || reasonCode) && !option) || (option?.needsNote && !reason.trim())) return;
  return {
    applicationId: row.applicationId, expectedVersion: row.version, requestId, targetStage: target.targetStage,
    ...(reviewWaivers && { reviewWaivers }),
    ...(row.flowVersion && row.visitId ? { flowVersion: row.flowVersion, visitId: row.visitId } : {}),
    ...(option && { reasonCode: option.code }),
    ...(reason.trim() && { reason: reason.trim() }),
  };
}
