import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { Opening } from '/@/types/opening/opening-types';
import type { Interview, InterviewResult } from '/@/types/interview/interview-types';

export function interviewAccess(company: RecruitingCompany, employeeId: number) {
  const grants = company.assignments.filter(item => item.companyId === company.companyId &&
    item.employeeId === employeeId && item.status === 'ACTIVE' &&
    (item.departmentId == null || company.departmentIds.includes(item.departmentId)));
  const owners = grants.filter(item => item.roleCode === 'R04' &&
    ['OPENING_READ', 'APPLICATION_READ', 'INTERVIEW_SCHEDULE'].every(action => item.actions.includes(action)));
  const reviewers = grants.filter(item => item.roleCode === 'R09' && item.actions.includes('INTERVIEW_RESULT'));
  return {
    employeeId,
    review: reviewers.length > 0,
    schedule: owners.length > 0,
    owns: (job: Opening) => job.intakeStatus !== 'CLOSED' && job.companyId === company.companyId && job.ownerEmployeeId === employeeId &&
      company.departmentIds.includes(job.departmentId) && owners.some(item => (!job.confidential || item.actions.includes('OPENING_CONFIDENTIAL_READ')) &&
        item.assignmentId === job.ownerAssignmentId &&
        (item.departmentId == null || item.departmentId === job.departmentId)),
    ownerAttendance: owners.some(item => item.actions.includes('INTERVIEW_ATTENDANCE')),
    reviewerAttendance: reviewers.some(item => item.actions.includes('INTERVIEW_ATTENDANCE')),
  };
}

export type InterviewAccess = ReturnType<typeof interviewAccess>;

export function reviewer(access: InterviewAccess, row: Interview) {
  return access.review && row.interviewerEmployeeId === access.employeeId;
}

/** The list redacts other reviewers' contributions until the viewer can read the summary. */
export function reviewStatusLabel(employeeId: number, row: Interview) {
  if (row.participantRole === 'OBSERVER') return '无需评价';
  if (row.interviewerEmployeeId !== employeeId && !row.canReadSummary) return '—';
  if (row.reviewWaived) return '缺评已豁免';
  if (row.evaluated) return '已评价';
  if (row.attendance === 'ABSENT' || row.attendance === 'CANCELLED') return '无需评价';
  return '未评价';
}

function activeVisit(row: Interview) {
  return (row.currentVisit === true || row.issuedVisit === true) && Number.isSafeInteger(row.visitId) && row.visitId > 0 &&
    Number.isSafeInteger(row.flowVersion) && row.flowVersion > 0;
}

export function canAttend(access: InterviewAccess, row: Interview) {
  return activeVisit(row) && row.canAttend === true && row.attendance === 'PENDING' &&
    (access.ownerAttendance || (reviewer(access, row) && access.reviewerAttendance));
}

export function canEvaluate(access: InterviewAccess, row: Interview) {
  return activeVisit(row) && reviewer(access, row) && row.participantRole !== 'OBSERVER' && !row.reviewWaived && row.canEvaluate === true && row.attendance === 'PRESENT' && !row.evaluated;
}

export function canCorrect(access: InterviewAccess, row: Interview) {
  return activeVisit(row) && reviewer(access, row) && row.participantRole === 'SCORER' &&
    row.canCorrect === true && row.attendance === 'PRESENT' && row.evaluated && !row.reviewWaived;
}

export function resultBody(access: InterviewAccess, row: Interview, choice: 'PRESENT' | 'ABSENT' | 'EVALUATION',
  input: string, requestId: string, review?: { score?: number; privateNote: string; correctionReason?: string; draft?: boolean }, now = Date.now()): InterviewResult | string {
  const base = { participationId: row.participationId, expectedVersion: row.version, requestId };
  if (choice === 'EVALUATION') {
    if (canCorrect(access, row) && !review?.correctionReason?.trim()) return '请填写更正原因';
    if (!canEvaluate(access, row) && !canCorrect(access, row)) return '当前无法提交评价，请刷新日程';
    const conclusion = input.trim();
    if (review?.draft && canEvaluate(access, row)) {
      return { ...base, operation: 'EVALUATION', draft: true, ...(conclusion && { conclusion }),
        ...(review.score && { score: review.score }), ...(review.privateNote.trim() && { privateNote: review.privateNote.trim() }) };
    }
    if (!conclusion || conclusion.length > 1000) return '请填写 1 至 1000 字的评价';
    const score = review?.score;
    if (score == null || !Number.isInteger(score) || score < 1 || score > 5) return '请选择 1 至 5 分';
    const privateNote = review?.privateNote.trim() ?? '';
    if (privateNote.length > 1000) return '私密备注最多 1000 字';
    return { ...base, operation: 'EVALUATION', conclusion, score, ...(canCorrect(access, row) && { correctionReason: review?.correctionReason?.trim() }), ...(privateNote && { privateNote }) };
  }
  if (!canAttend(access, row)) return '当前无法登记出席，请刷新日程';
  if (choice === 'ABSENT') return { ...base, operation: 'ATTENDANCE', attendance: 'ABSENT' };
  const local = input.trim().replace(' ', 'T');
  const time = Date.parse(local + 'Z');
  if (!Number.isFinite(time) || new Date(time).toISOString().slice(0, 19) !== local) return '请按示例填写有效的实际出席时间';
  const actual = time - 8 * 3600000;
  if (actual > now) return '实际出席时间不能在未来';
  return { ...base, operation: 'ATTENDANCE', attendance: 'PRESENT', actualAt: new Date(actual).toISOString() };
}
