import test from 'node:test';
import assert from 'node:assert/strict';
import { ownerBoard, sharedBoard, actionKey, reactivateBody, eliminateBody, validFlows } from '../src/views/application/board-policy.ts';

const grant = { employeeId: 22, assignmentId: 8, roleCode: 'R04', companyId: 2, departmentId: 9, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_ELIMINATE', 'APPLICATION_REACTIVATE'], fields: [] };
const company = { companyId: 2, departmentIds: [9], assignments: [grant] };
const opening = { companyId: 2, openingId: 4, ownerEmployeeId: 22, ownerAssignmentId: 8, departmentId: 9 };
const access = ownerBoard(company, 22, opening, true, false, false, true, true);
const row = { openingId: 4, applicationId: 55, stage: 'ROUND_TWO', flowVersion: 2, visitId: 110, version: 4,
  allowedActions: ['APPLICATION_ELIMINATE'] };
const closed = { ...row, stage: 'ELIMINATED', visitId: null, terminalVisitId: 110, version: 5,
  allowedActions: ['APPLICATION_REACTIVATE'] };
const preview = { allowed: true, blockers: [], warnings: [], targets: [{ targetStage: 'ROUND_TWO' }],
  reasons: [{ code: 'CHECK', needsNote: true }, { code: 'SKILL', needsNote: false }] };

test('A11: elimination has no implicit selection and requires notes when configured, and is unavailable for blocked or closed visits', () => {
  assert.deepEqual(eliminateBody(access, row, preview, 'SKILL', 'first'), {
    applicationId: 55, expectedVersion: 4, flowVersion: 2, visitId: 110, reasonCode: 'SKILL', requestId: 'first',
  });
  for (const code of ['', 'CHECK', 'UNKNOWN']) assert.equal(typeof eliminateBody(access, row, preview, code, 'r'), 'string');
  for (const change of [{ allowed: false }, { blockers: ['未结预约'] }, { reasons: [] }])
    assert.equal(typeof eliminateBody(access, row, { ...preview, ...change }, 'SKILL', 'r'), 'string');
  for (const change of [{ stage: 'WAIT_RESPONSE' }, { visitId: null }, { allowedActions: [] }, { openingId: 8 }])
    assert.equal(actionKey(access, { ...row, ...change }, 'ELIMINATE'), undefined);
});

test('A11: only a terminated elimination visit with a permitted stage and verified intent can reactivate', () => {
  const command = reactivateBody(access, closed, preview, 'ROUND_TWO', ' REF-1 ', '2024-01-02 11:00:00', 'next');
  assert.deepEqual(command, { applicationId: 55, expectedVersion: 5, flowVersion: 2, visitId: 110,
    targetStage: 'ROUND_TWO', evidenceRef: 'REF-1', verifiedAt: '2024-01-02T03:00:00.000Z', requestId: 'next' });
  for (const change of [{ terminalVisitId: null }, { visitId: 109 }, { stage: 'WITHDRAWN' }, { stage: 'ARRIVED' },
    { stage: 'REJECTED' }, { allowedActions: [] }])
    assert.equal(actionKey(access, { ...closed, ...change }, 'REACTIVATE'), undefined);
  for (const [target, evidence] of [['ROUND_TWO', '  '], ['ROUND_TWO', 'X'.repeat(121)], ['OTHER', 'REF-1']])
    assert.equal(typeof reactivateBody(access, closed, preview, target, evidence, '2024-01-02 11:00:00', 'next'), 'string');
});

test('A11: read, advance and shared grants never imply closure permissions; terminal column is separate', () => {
  const noMenu = ownerBoard(company, 22, opening, true, true);
  const unassigned = ownerBoard({ ...company, assignments: [{ ...grant, actions: grant.actions.slice(0, 2) }] },
    22, opening, true, true, true, true, true);
  for (const rights of [noMenu, unassigned, sharedBoard(4, [grant], true)]) {
    assert.equal(actionKey(rights, row, 'ELIMINATE'), undefined);
    assert.equal(actionKey(rights, closed, 'REACTIVATE'), undefined);
  }
  const nodes = Array.from({ length: 64 }, (_, index) => ({ key: 'S' + index, label: '节点' }));
  assert.ok(validFlows([{ flowVersion: 2, nodes: [...nodes, { key: 'ELIMINATED', label: '已淘汰' }] }]));
});
