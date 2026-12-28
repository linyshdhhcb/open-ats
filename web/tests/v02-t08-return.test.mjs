import assert from 'node:assert/strict';
import test from 'node:test';
import { ownerBoard, sharedBoard, returnKey, returnBody } from '../src/views/application/board-policy.ts';

const grant = { employeeId: 22, assignmentId: 8, roleCode: 'R04', companyId: 2, departmentId: 9, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_RETURN_STAGE'], fields: [] };
const company = { companyId: 2, departmentIds: [9], assignments: [grant] };
const opening = { companyId: 2, openingId: 4, ownerEmployeeId: 22, ownerAssignmentId: 8, departmentId: 9 };
const access = ownerBoard(company, 22, opening, true, false, true);
const row = { openingId: 4, applicationId: 55, stage: 'ROUND_TWO', flowVersion: 2, visitId: 110, version: 4,
  allowedActions: ['APPLICATION_RETURN_STAGE'] };
const key = { applicationId: 55, flowVersion: 2, visitId: 110, expectedVersion: 4 };
const target = { targetStage: 'ROUND_ONE', reasonRequired: true, reasons: [{ code: 'MORE', needsNote: true }] };
const preview = { allowed: true, blockers: [], warnings: ['旧稿失效'], targets: [target] };

test('A08: return requires the same owner grant, platform action, card permission, and a current visit', () => {
  assert.deepEqual(returnKey(access, row), key);
  assert.equal(access.advance, false);
  const split = { ...company, assignments: [{ ...grant, actions: grant.actions.slice(0, 2) }, { ...grant, assignmentId: 11 }] };
  for (const other of [ownerBoard(split, 22, opening, true, true, true), ownerBoard(company, 22, opening, true, true, false),
    sharedBoard(4, [grant], true)]) assert.equal(returnKey(other, row), undefined);
  for (const change of [{ openingId: 5 }, { visitId: null }, { flowVersion: 0 }, { allowedActions: ['APPLICATION_ADVANCE'] }])
    assert.equal(returnKey(access, { ...row, ...change }), undefined);
});

test('A08: return body is bound to the exact previous visit and the selected path reason', () => {
  const command = returnBody(access, row, preview, 'ROUND_ONE', 'MORE', '  补充核实  ', 'r');
  assert.deepEqual(command, { ...key, targetStage: 'ROUND_ONE', reasonCode: 'MORE', reason: '补充核实', requestId: 'r' });
  for (const [stage, code, reason] of [['OTHER', 'MORE', '核实'], ['ROUND_ONE', '', '核实'], ['ROUND_ONE', 'OTHER', '核实'],
    ['ROUND_ONE', 'MORE', ' '], ['ROUND_ONE', 'MORE', 'x'.repeat(201)]])
    assert.equal(typeof returnBody(access, row, preview, stage, code, reason, 'r'), 'string');
  const next = returnBody(access, { ...row, visitId: 112, version: 6 }, preview, 'ROUND_ONE', 'MORE', '核实', 'new');
  assert.equal(next.visitId, 112);
  assert.equal(next.expectedVersion, 6);
  assert.equal(command.visitId, 110);
});

test('A09: pending interviews block return, warnings alone allow confirmation, system paths are never generic returns', () => {
  for (const change of [{ allowed: false }, { blockers: ['预约待处置'] }, { targets: [] }])
    assert.equal(typeof returnBody(access, row, { ...preview, ...change }, 'ROUND_ONE', 'MORE', '补充', 'r'), 'string');
  for (const targetStage of ['ROUND_TWO', 'PENDING_ARRIVAL', 'WAIT_RESPONSE', 'REJECTED', 'ARRIVED'])
    assert.equal(typeof returnBody(access, row, { ...preview, targets: [{ ...target, targetStage }] }, targetStage, 'MORE', '补充', 'r'), 'string');
});
