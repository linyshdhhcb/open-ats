import assert from 'node:assert/strict';
import test from 'node:test';
import { flowLibraryAccess } from '../src/views/recruiting/assignment-policy.ts';
import { boardGrants, cancelStage, stageFailure } from '../src/views/application/board-policy.ts';
import { canAttend, canEvaluate, resultBody } from '../src/views/interview/interview-policy.ts';
import { receiptText } from '../src/utils/application-stage-utils.ts';

test('a config-only R02 can load the flow library without gaining any application board grants', () => {
  const admin = { companyId: 91, employeeId: 5, roleCode: 'R02', status: 'ACTIVE', actions: ['MANAGE_ASSIGNMENTS'] };
  const company = { companyId: 91, assignments: [admin], configActions: ['FLOW_READ'] };
  assert.equal(flowLibraryAccess(company, 5, true), true);
  assert.deepEqual(boardGrants(company, 5), []);
  assert.equal(flowLibraryAccess(company, 5, false), false);
  assert.equal(flowLibraryAccess(company, 7, true), false);
  for (const change of [{ companyId: 92 }, { configActions: ['FLOW_EDIT'] }, { configActions: undefined },
    { assignments: [{ ...admin, status: 'REVOKED' }] }, { assignments: [{ ...admin, roleCode: 'R04' }] }]) {
    assert.equal(flowLibraryAccess({ ...company, ...change }, 5, true), false);
  }
});

test('known errors refresh the board; only unknown results may be retried with the same command', () => {
  assert.equal(stageFailure({ data: { code: 30005 } }), 'denied');
  assert.equal(stageFailure({ response: { status: 403 } }), 'denied');
  assert.equal(stageFailure({ data: { code: 40001 } }), 'conflict');
  assert.equal(stageFailure(new Error('offline')), 'retry');
  assert.equal(cancelStage(true), 'conflict');
  assert.equal(cancelStage(false, false), 'conflict');
  assert.equal(cancelStage(false, true), 'close');
});

test('previously completed stage commands are identified as receipts, never asserted as the live status', () => {
  const result = { applicationId: 55, flowVersion: 2, stage: 'SECOND', stageLabel: '复筛', visitId: 41 };
  assert.match(receiptText(result), /操作回执.*复筛.*访问 #41.*看板为准/);
  assert.match(receiptText(result, true), /登记回执.*首访 #41.*应聘记录/);
  assert.match(receiptText({ ...result, stage: 'ELIMINATED', visitId: null }), /已淘汰.*已结案/);
});

test('only the original authorized participant can add an evaluation to an issued visit', () => {
  const access = { employeeId: 7, review: true, reviewerAttendance: true };
  const row = { flowVersion: 2, visitId: 9, version: 3, participationId: 71, interviewerEmployeeId: 7,
    issuedVisit: true, currentVisit: false, attendance: 'PENDING', canAttend: true, canEvaluate: true, evaluated: false };
  assert.equal(canAttend(access, row), true);
  assert.equal(canAttend(access, { ...row, canAttend: false }), false);
  const arrived = { ...row, attendance: 'PRESENT' };
  assert.deepEqual(resultBody(access, arrived, 'EVALUATION', '通过', 'once', { score: 4, privateNote: '' }), {
    participationId: 71, expectedVersion: 3, requestId: 'once', operation: 'EVALUATION', conclusion: '通过', score: 4,
  });
  for (const change of [{ issuedVisit: false }, { canEvaluate: false }, { visitId: null }, { evaluated: true },
    { interviewerEmployeeId: 8 }]) assert.equal(canEvaluate(access, { ...arrived, ...change }), false);
});
