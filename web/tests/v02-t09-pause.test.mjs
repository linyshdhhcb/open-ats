import test from 'node:test';
import assert from 'node:assert/strict';
import { actionKey, canAdvance, ownerBoard, sharedBoard, pauseBody, resumeBody, reviewToday } from '../src/views/application/board-policy.ts';

const actions = ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_WITHDRAW', 'APPLICATION_ELIMINATE',
  'APPLICATION_PAUSE', 'APPLICATION_RESUME', 'APPLICATION_ADVANCE', 'APPLICATION_RETURN_STAGE'];
const grant = { employeeId: 22, assignmentId: 8, roleCode: 'R04', companyId: 2, departmentId: 9, status: 'ACTIVE', actions, fields: [] };
const company = { companyId: 2, departmentIds: [9], assignments: [grant] };
const job = { companyId: 2, openingId: 4, ownerEmployeeId: 22, ownerAssignmentId: 8, departmentId: 9 };
const owner = (pause = true, resume = true, scope = company) =>
  ownerBoard(scope, 22, job, true, true, true, true, false, true, pause, resume);
const row = { openingId: 4, applicationId: 55, stage: 'ROUND_TWO', flowVersion: 2, visitId: 110, version: 4,
  paused: false, allowedActions: actions, canAdvance: true, targets: [{ targetStage: 'NEXT', reasons: [] }] };
const card = { ...row, paused: true, pauseId: 66, version: 5 };
const preview = { allowed: true, blockers: [], warnings: [], targets: [], handlerAssignmentId: 8,
  reasons: [{ code: 'WAIT', needsNote: true }], dispositions: [] };
const submit = (impact = preview, confirmed = [], date = reviewToday(), note = '核对') =>
  pauseBody(owner(), row, impact, 'WAIT', note, ' 核实意向 ', date, confirmed, 'request');

test('A12: owner action, menu and card permission are all required, never inferred from read access', () => {
  assert.equal(actionKey(owner(), row, 'PAUSE').visitId, 110);
  assert.equal(actionKey(owner(false), row, 'PAUSE'), undefined);
  assert.equal(actionKey(owner(true, false), card, 'RESUME'), undefined);
  assert.equal(actionKey(sharedBoard(4, [grant], true), row, 'PAUSE'), undefined);
  assert.equal(actionKey(owner(), { ...row, allowedActions: [] }, 'PAUSE'), undefined);
  assert.equal(owner(true, true, { ...company, assignments: [{ ...grant, validUntil: '2020-01-01' }] }), undefined);
  for (const stage of ['ARRIVED', 'REJECTED', 'PENDING_ARRIVAL', 'WAIT_RESPONSE', 'WITHDRAWN', 'ELIMINATED'])
    assert.equal(actionKey(owner(), { ...row, stage }, 'PAUSE'), undefined);
});

test('A12/C05: only confirmed known dispositions can be submitted, missing data blocks, Beijing calendar enforced', () => {
  assert.equal(reviewToday(Date.parse('2028-12-31T16:00Z')), '2029-01-01');
  assert.equal(submit().resumeCondition, '核实意向');
  for (const date of ['2020-01-01', '2099-02-30', '']) assert.equal(typeof submit(preview, [], date), 'string');
  assert.equal(typeof submit(preview, [], reviewToday(), '  '), 'string');
  const dispositions = [{ type: 'INTERVIEW', id: 2, version: 1, decision: 'KEEP', handlerAssignmentId: 8 },
    { type: 'DRAFT', id: 4, version: 2, decision: 'INVALIDATE', handlerAssignmentId: 8 }];
  assert.deepEqual(submit({ ...preview, dispositions }, [0, 1]).dispositions, dispositions);
  assert.equal(typeof submit({ ...preview, dispositions }, [0]), 'string');
  for (const change of [{ dispositions: null }, { dispositions: [{ ...dispositions[0], decision: 'CANCEL' }] },
    { handlerAssignmentId: 9 }, { blockers: ['受限'] }, { allowed: false }])
    assert.equal(typeof submit({ ...preview, ...change }, [0, 1]), 'string');
});

test('A13/A37: paused cards preserve withdrawal and resume only, same visit requires current pause ID and valid proof', () => {
  assert.ok(canAdvance(owner(), row));
  assert.equal(canAdvance(owner(), card), false);
  for (const action of ['RETURN', 'ELIMINATE', 'PAUSE']) assert.equal(actionKey(owner(), card, action), undefined);
  assert.equal(actionKey(owner(), card, 'WITHDRAW').visitId, 110);
  assert.equal(actionKey(owner(), { ...card, needsReassignment: true }, 'RESUME'), undefined);
  const resume = (pauseId, ref = '核实_1') => resumeBody(owner(), card, { ...preview, pauseId }, ref, 'request');
  assert.deepEqual(resume(66), { applicationId: 55, visitId: 110, expectedVersion: 5, flowVersion: 2,
    pauseId: 66, evidenceRef: '核实_1', requestId: 'request' });
  for (const proof of [' ', '/private', 'https://example.org', 'a'.repeat(121)]) assert.equal(typeof resume(66, proof), 'string');
  assert.equal(typeof resume(65), 'string');
});
