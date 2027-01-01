import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { interviewAccess, canEvaluate, canAttend, resultBody, reviewStatusLabel } from '../src/views/interview/interview-policy.ts';
import { displaySlotTime, localTime, scheduleBody } from '../src/views/interview/schedule-policy.ts';
import { canRevoke } from '../src/views/recruiting/assignment-policy.ts';

const grant = { employeeId: 11, companyId: 7, departmentId: 2, roleCode: 'R04', assignmentId: 45, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'INTERVIEW_SCHEDULE', 'INTERVIEW_ATTENDANCE'] };
const reviewer = { ...grant, roleCode: 'R09', assignmentId: 46, actions: ['INTERVIEW_RESULT', 'INTERVIEW_ATTENDANCE'] };
const company = (...assignments) => ({ companyId: 7, departmentIds: [2, 3], assignments });
const access = (...items) => interviewAccess(company(...items), 11);
const job = { ownerEmployeeId: 11, companyId: 7, departmentId: 2, ownerAssignmentId: 45 };
const row = { flowVersion: 1, visitId: 22, currentVisit: true, participationId: 3, interviewerEmployeeId: 11, version: 2, attendance: 'PENDING', canAttend: true, canEvaluate: true, evaluated: false };
const present = { ...row, attendance: 'PRESENT' };

test('R04 and R09 use distinct grants even when held by one employee', () => {
  assert.equal(access(grant).owns(job), true);
  assert.equal(access(reviewer).owns(job), false);
  assert.equal(access(grant).review, false);
  assert.equal(canEvaluate(access(grant), present), false);
  assert.equal(canEvaluate(access(grant, reviewer), present), true);
  assert.equal(canEvaluate(access(reviewer), present), true);
  for (const change of [
    { departmentId: 3 }, { assignmentId: 47 }, { roleCode: 'R03' }, { employeeId: 15 }, { companyId: 9 },
    { status: 'REVOKED' }, { actions: ['INTERVIEW_SCHEDULE'] },
  ]) assert.equal(access({ ...grant, ...change }).owns(job), false);
  const manager = { ...grant, employeeId: 16, roleCode: 'R02', departmentId: null, actions: ['MANAGE_ASSIGNMENTS'] };
  assert.equal(canRevoke(reviewer, company(manager), 16), true);
  assert.equal(canRevoke(reviewer, company(manager), 11), false);
});

test('attend once and evaluate only your own present, assigned, unevaluated participation', () => {
  assert.equal(canAttend(access(grant), row), true);
  assert.equal(canAttend(access(reviewer), row), true);
  assert.equal(canAttend(access(reviewer), { ...row, canAttend: false }), false);
  assert.equal(canAttend(access({ ...reviewer, actions: ['INTERVIEW_RESULT'] }), row), false);
  assert.equal(canAttend(access(reviewer), present), false);
  assert.equal(canEvaluate(access({ ...reviewer, status: 'REVOKED' }), present), false);
  for (const change of [{ attendance: 'ABSENT' }, { attendance: 'PENDING' }, { evaluated: true }, { canEvaluate: false }, { interviewerEmployeeId: 22 }]) {
    assert.equal(canEvaluate(access(reviewer), { ...present, ...change }), false);
  }
});

test('redacted agenda statuses remain neutral and waivers never appear as reviews', () => {
  const other = { ...present, interviewerEmployeeId: 22, participantRole: 'SCORER', canReadSummary: false };
  for (const state of [{ evaluated: true }, { evaluated: false }, { reviewWaived: true }]) {
    assert.equal(reviewStatusLabel(11, { ...other, ...state }), '—');
  }
  assert.equal(reviewStatusLabel(11, { ...other, canReadSummary: true, evaluated: true }), '已评价');
  assert.equal(reviewStatusLabel(11, { ...other, canReadSummary: true, reviewWaived: true }), '缺评已豁免');
  assert.equal(reviewStatusLabel(22, { ...other, reviewWaived: true }), '缺评已豁免');
  assert.equal(reviewStatusLabel(22, { ...other, participantRole: 'OBSERVER' }), '无需评价');
  assert.equal(canEvaluate(access(reviewer), { ...present, reviewWaived: true }), false);
});

test('operation-specific payloads exclude unrelated fields and use participation version', () => {
  const base = { participationId: 3, expectedVersion: 2, requestId: 'req' };
  assert.deepEqual(resultBody(access(grant), row, 'ABSENT', 'ignored', 'req'), { ...base, operation: 'ATTENDANCE', attendance: 'ABSENT' });
  assert.deepEqual(resultBody(access(grant), row, 'PRESENT', '2025-02-01 00:01:02', 'req'),
    { ...base, operation: 'ATTENDANCE', attendance: 'PRESENT', actualAt: '2025-01-31T16:01:02.000Z' });
  assert.deepEqual(resultBody(access(reviewer), present, 'EVALUATION', ' 通过 ', 'req', { score: 4, privateNote: ' 本人笔记 ' }),
    { ...base, operation: 'EVALUATION', conclusion: '通过', score: 4, privateNote: '本人笔记' });
  for (const score of [undefined, 0, 6, 2.5]) {
    assert.equal(typeof resultBody(access(reviewer), present, 'EVALUATION', '内容', 'req', { score, privateNote: '' }), 'string');
  }
  assert.equal(typeof resultBody(access(reviewer), { ...present, participantRole: 'OBSERVER' }, 'EVALUATION', '内容', 'req', { score: 5, privateNote: '' }), 'string');
  for (const value of ['', '2099-01-02 00:00:00', '2025-02-31 08:22:13']) {
    assert.equal(typeof resultBody(access(grant), row, 'PRESENT', value, 'req'), 'string');
  }
  assert.equal(typeof resultBody(access(reviewer), present, 'EVALUATION', ' ', 'req'), 'string');
});

const draft = { startLocal: '2025-02-01 10:00:00', endLocal: '2025-02-01 11:00:00', location: '会议室',
  startOffset: '', endOffset: '', zoneId: 'Asia/Shanghai' };
const card = { flowVersion: 1, visitId: 22, eligibleFor: 'SCHEDULE', stage: 'INTERVIEW', applicationId: 12, version: 8, openingId: 20 };
const build = change => scheduleBody({ ...draft, ...change }, card, 20, 11, 'req');

test('schedule captures application version, preserves wall time and rejects other stages', () => {
  assert.deepEqual(build({}), { flowVersion: 1, visitId: 22, applicationId: 12, expectedVersion: 8, requestId: 'req', interviewerEmployeeId: 11,
    startLocal: '2025-02-01T10:00:00', endLocal: '2025-02-01T11:00:00', zoneId: 'Asia/Shanghai', location: '会议室' });
  assert.equal(localTime('2025-02-01T02:00:00Z', draft.zoneId), draft.startLocal);
  assert.equal(typeof scheduleBody(draft, { ...card, stage: 'SCREENING' }, 20, 11, 'req'), 'string');
  assert.equal(typeof scheduleBody(draft, card, 21, 11, 'req'), 'string');
  for (const change of [{ location: '' }, { endLocal: draft.startLocal }, { zoneId: 'invalid' }, { startOffset: '+02:00' }]) {
    assert.equal(typeof build(change), 'string');
  }
});

test('rejects DST gaps and resolves repeated wall times by explicit offset', () => {
  const zoneId = 'America/New_York';
  assert.match(build({ zoneId, startLocal: '2025-03-09 02:30:00' }), /不存在/);
  const fold = { zoneId, startLocal: '2025-11-02 01:45:00', endLocal: '2025-11-02 01:15:00' };
  assert.match(build(fold), /两次/);
  assert.equal(build({ ...fold, startOffset: '-04:00', endOffset: '-05:00' }).endOffset, '-05:00');
});

test('the two New York 01:30 appointments display different offsets', () => {
  for (const locale of ['zh_CN', 'zh_TW']) {
    assert.match(displaySlotTime('2038-11-07T06:30:00Z', 'Asia/Shanghai', locale), /GMT[+]8(?:\s|$)/);
  }
  assert.match(displaySlotTime('2038-11-07T05:30:00Z', 'America/New_York', 'en-US'), /GMT-4/);
  assert.match(displaySlotTime('2038-11-07T06:30:00Z', 'America/New_York', 'en-US'), /GMT-5/);
  assert.match(displaySlotTime('2038-11-07T06:30:00Z', 'Asia/Shanghai', 'en-US'), /GMT\+8/);
});

test('interview API uses the authorized POST routes', async t => {
  const stub = 'export const postRequest = (url, data) => [url, data];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { interviewApi } = await import('../src/api/interview/interview-api.ts');
  assert.deepEqual(interviewApi.reviewSummary(12), ['/interview/reviewSummary', { interviewId: 12 }]);
  const payloads = { schedule: build({}), arrangement: { action: "CANCEL", participationId: 3, expectedVersion: 2 }, queryPage: { companyId: 7, pageNum: 1, pageSize: 10 },
    result: resultBody(access(reviewer), present, 'EVALUATION', '通过', 'req', { score: 5, privateNote: '' }) };
  for (const [name, data] of Object.entries(payloads)) assert.deepEqual(interviewApi[name](data), ['/interview/' + name, data]);
});

test('draft and revision use the captured participation version and never bypass scorer eligibility', () => {
  const subject = { ...present, participantRole: 'SCORER' };
  assert.deepEqual(resultBody(access(reviewer), subject, 'EVALUATION', 'unfinished', 'save',
    { draft: true, privateNote: '' }), {
      operation: 'EVALUATION', participationId: 3, expectedVersion: 2, requestId: 'save', draft: true, conclusion: 'unfinished',
  });
  const submitted = { ...subject, evaluated: true, canEvaluate: false, canCorrect: true };
  const revision = (actor, target, reason) => resultBody(actor, target, 'EVALUATION', 'edited', 'revision',
    { correctionReason: reason, score: 4, privateNote: 'mine' });
  assert.equal(revision(access(reviewer), submitted, 'typo').correctionReason, 'typo');
  assert.equal(typeof revision(access(reviewer), submitted, '  '), 'string');
  assert.equal(typeof revision(access(grant), submitted, 'typo'), 'string');
  assert.equal(typeof revision(access(reviewer), { ...submitted, reviewWaived: true }, 'typo'), 'string');
});
