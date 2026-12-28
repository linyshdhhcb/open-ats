import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { OpeningDetail, SeatChange, FullNoticeChange, CapacityAction, Opening, OpeningCommand } from '/@/types/opening/opening-types';

type Action = 'OPENING_CREATE' | 'OPENING_READ' | 'OPENING_REASSIGN';

export function allowedDepartments(company: RecruitingCompany, employeeId: number, action: Action) {
  return company.departmentIds.filter(id => company.assignments.some(grant =>
    grant.employeeId === employeeId && grant.companyId === company.companyId &&
    grant.status === 'ACTIVE' && (grant.departmentId == null || grant.departmentId === id) &&
    (grant.roleCode === 'R03' || (grant.roleCode === 'R04' && action !== 'OPENING_REASSIGN')) &&
    grant.actions.includes(action)
  ));
}

export const intakeLabels = { ACCEPTING: '收件中', STOPPED: '已停收', CLOSED: '已关岗' };
export const commandLabels = { reassign: '改派', setConfidentiality: '调整保密', stopIntake: '停收', resumeIntake: '恢复收件' };
const actions = {
  reassign: 'OPENING_REASSIGN', setConfidentiality: 'OPENING_CONFIDENTIALITY',
  stopIntake: 'OPENING_STOP_INTAKE', resumeIntake: 'OPENING_RESUME_INTAKE',
} as const;

export function canCreateConfidential(company: RecruitingCompany, employeeId: number, departmentId: number) {
  return allowedDepartments(company, employeeId, 'OPENING_CREATE').includes(departmentId) &&
    company.assignments.some(grant => grant.employeeId === employeeId && grant.companyId === company.companyId &&
      grant.status === 'ACTIVE' && (grant.departmentId == null || grant.departmentId === departmentId) &&
      (grant.roleCode === 'R03' || grant.roleCode === 'R04') && grant.actions.includes('OPENING_CREATE') &&
      grant.actions.includes('OPENING_READ') && grant.actions.includes('OPENING_CONFIDENTIAL_READ') &&
      grant.actions.includes('OPENING_CONFIDENTIALITY'));
}

export function readableGrants(company: RecruitingCompany, employeeId: number, opening: Opening) {
  if (company.companyId !== opening.companyId || !company.departmentIds.includes(opening.departmentId)) return [];
  return company.assignments.filter(grant => {
    const owner = opening.ownerEmployeeId === employeeId && opening.ownerAssignmentId === grant.assignmentId;
    return (grant.validUntil == null || Date.parse(grant.validUntil) > Date.now()) &&
      grant.companyId === company.companyId && grant.employeeId === employeeId && grant.status === 'ACTIVE' &&
      (grant.departmentId == null || grant.departmentId === opening.departmentId) && grant.actions.includes('OPENING_READ') &&
      (!opening.confidential || (owner && grant.actions.includes('OPENING_CONFIDENTIAL_READ'))) &&
      (grant.roleCode === 'R03' || (grant.roleCode === 'R04' && owner));
  });
}

export function withinReadScope(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return readableGrants(company, employeeId, opening).length > 0;
}

export function canChooseFlow(company: RecruitingCompany, employeeId: number, departmentId: number) {
  return company.departmentIds.includes(departmentId) && company.assignments.some(grant =>
    grant.employeeId === employeeId && grant.companyId === company.companyId && grant.status === 'ACTIVE' &&
    (grant.roleCode === 'R03' || grant.roleCode === 'R04') &&
    (grant.departmentId == null || grant.departmentId === departmentId) &&
    grant.actions.includes('OPENING_CREATE') && grant.actions.includes('OPENING_BIND_FLOW'));
}

export function canBindFlow(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return opening.allowedActions?.includes('OPENING_BIND_FLOW') &&
    readableGrants(company, employeeId, opening).some(grant => grant.actions.includes('OPENING_BIND_FLOW'));
}

export function canRevise(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return opening.allowedActions?.includes('OPENING_REVISE_JD') &&
    readableGrants(company, employeeId, opening).some(grant => grant.actions.includes('OPENING_REVISE_JD'));
}

export function canReassign(company: RecruitingCompany, employeeId: number, opening: Opening) {
  return readableGrants(company, employeeId, opening).some(grant =>
    grant.roleCode === 'R03' && grant.actions.includes('OPENING_REASSIGN'));
}

export function canChange(company: RecruitingCompany, employeeId: number, opening: Opening, command: OpeningCommand) {
  if (!opening.allowedActions?.includes(actions[command])) return false;
  if (command === 'reassign') return canReassign(company, employeeId, opening);
  if (opening.intakeStatus === 'CLOSED') return false;
  if (command === 'stopIntake' && opening.intakeStatus !== 'ACCEPTING') return false;
  if (command === 'resumeIntake' && opening.intakeStatus !== 'STOPPED') return false;
  return readableGrants(company, employeeId, opening).some(grant => grant.actions.includes(actions[command]) &&
    (command !== 'setConfidentiality' || grant.actions.includes('OPENING_CONFIDENTIAL_READ')));
}

export const seatGroups = { IDLE: '空闲', WAIT_RESPONSE: '待答复', PENDING_ARRIVAL: '待入职', PENDING_RELEASE: '待释放或异常', ARRIVED: '已到岗' };
export const capacityLabels = { freezeSeat: '冻结', unfreezeSeat: '解冻', ackFullNotice: '暂不关岗' };
export const capacityMenus = { freezeSeat: 'opening:freezeSeat', unfreezeSeat: 'opening:unfreezeSeat', ackFullNotice: 'opening:close' };
const capacityGrants = { freezeSeat: 'OPENING_FREEZE_SEAT', unfreezeSeat: 'OPENING_UNFREEZE_SEAT', ackFullNotice: 'OPENING_CLOSE' };

function positive(value?: number): value is number {
  return value != null && Number.isSafeInteger(value) && value > 0;
}

export function balanced(opening: Opening) {
  const groups = [opening.idleCount, opening.waitingResponseCount, opening.pendingArrivalCount,
    opening.pendingReleaseCount, opening.arrivedCount];
  return [...groups, opening.frozenCount, opening.availableCount].every(n => Number.isSafeInteger(n) && n >= 0) &&
    groups.reduce((sum, count) => sum + count, 0) === opening.effectiveCount &&
    opening.availableCount <= opening.idleCount && opening.frozenCount + opening.availableCount <= opening.effectiveCount;
}

export function pendingNotice(opening: Opening) {
  return opening.intakeStatus !== 'CLOSED' && opening.fullNoticeStatus === 'PENDING' && positive(opening.effectiveCount) &&
    opening.seatCount === opening.effectiveCount && balanced(opening) &&
    opening.arrivedCount === opening.effectiveCount;
}

export function canManageSeat(company: RecruitingCompany, employeeId: number, opening: OpeningDetail,
  action: CapacityAction, seatId?: number) {
  const grant = capacityGrants[action];
  if (!positive(opening.periodId) || !positive(opening.version) || !positive(opening.openingId) ||
    !opening.allowedActions?.includes(grant) ||
    !readableGrants(company, employeeId, opening).some(item => item.actions.includes(grant))) return false;
  if (action === 'ackFullNotice') return pendingNotice(opening) && positive(opening.fullFactId) &&
    opening.seats.length === opening.effectiveCount &&
    opening.seats.every(item => item.groupCode === 'ARRIVED' && !item.anomaly);
  const seat = opening.seats.find(item => item.seatId === seatId);
  if (!seat || !positive(seatId) || !positive(seat.version)) return false;
  if (action === 'unfreezeSeat') return seat.frozen === true && positive(seat.freezeId);
  return opening.intakeStatus !== 'CLOSED' && seat.frozen === false && seat.anomaly === false && seat.freezeId == null &&
    seat.status !== 'FILLED' && seat.groupCode !== 'ARRIVED' && Object.hasOwn(seatGroups, seat.groupCode);
}

export function capacityBody(company: RecruitingCompany, employeeId: number, opening: OpeningDetail,
  action: CapacityAction, seatId: number | undefined, input: string, requestId: string): SeatChange | FullNoticeChange | string {
  if (!canManageSeat(company, employeeId, opening, action, seatId)) return '职位或权限已变化，请刷新后重试';
  const key = { openingId: opening.openingId, expectedVersion: opening.version, periodId: opening.periodId, requestId };
  if (action === 'ackFullNotice' && opening.fullFactId) return { ...key, fullFactId: opening.fullFactId };
  const seat = opening.seats.find(item => item.seatId === seatId);
  if (!seat) return '请重新选择席位';
  const reason = input.trim();
  if (!reason || reason.length > 200) return '请填写' + capacityLabels[action] + '原因，最多 200 字';
  return { ...key, seatId: seat.seatId, expectedSeatVersion: seat.version, reason,
    ...(action === 'unfreezeSeat' && { freezeId: seat.freezeId }) };
}
