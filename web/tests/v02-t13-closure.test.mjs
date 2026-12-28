import test from 'node:test';
import assert from 'node:assert/strict';
import { lifecycleAccess, lifecycleBody, completePreview, selection, canAct } from '../src/views/opening/lifecycle-policy.ts';
import { offerAccess } from '../src/views/offer/offer-policy.ts';
import { interviewAccess } from '../src/views/interview/interview-policy.ts';
import { readableGrants } from '../src/views/opening/opening-policy.ts';
import { canAdvance, actionKey } from '../src/views/application/board-policy.ts';
import { caseSource } from '../src/views/application/case-policy.ts';

const actions = ['OPENING_READ','OPENING_CLOSE','OPENING_REOPEN','OPENING_REASSIGN_DISPOSITION','OPENING_RESOLVE_DISPOSITION'];
const job = { openingId: 7, companyId: 1, departmentId: 2, ownerEmployeeId: 8, ownerAssignmentId: 12, intakeStatus: 'ACCEPTING',
  periodId: 22, version: 4, availableCount: 1, allowedActions: actions };
const grant = { companyId: 1, departmentId: 2, roleCode: 'R03', employeeId: 8, assignmentId: 12, actions, status: 'ACTIVE', fields: [] };
const access = (opening = job, actor = grant, missing = '') => lifecycleAccess(opening,
  readableGrants({ companyId: 1, departmentIds: [2], assignments: [actor] }, 8, opening), menu => menu !== missing);
const item = { objectType: 'APPLICATION', objectId: 41, objectVersion: 3, objectDigest: 'aa',
  decisionOptions: ['CONTINUE'], handlerAssignmentId: 12 };
const preview = { previewDigest: 'verified', blockers: [], disabledModules: ['PUBLISH','MESSAGE'],
  items: Array.from({ length: 9 }, (_, i) => ({ ...item, objectId: i + 1 })) };
const choices = preview.items.map(() => ({ decision: 'CONTINUE', resolutionRef: '' }));
const close = (plan = preview, decisions = choices, reason = '核实') =>
  lifecycleBody(job, access(), 'close', reason, 'request', undefined, '', plan, decisions);

test('A24/A42: every page and object digest included; preview errors, duplicates, missing assignment and partial selection block closing', () => {
  const output = close();
  assert.equal(output.dispositions.length, 9);
  assert.equal(output.previewDigest, 'verified');
  assert.deepEqual(output.dispositions[8], { objectType: 'APPLICATION', objectId: 9, objectVersion: 3,
    objectDigest: 'aa', decision: 'CONTINUE', handlerAssignmentId: 12 });
  assert.equal(typeof close(preview, choices.slice(0, 8)), 'string');
  assert.equal(typeof close(preview, [...choices.slice(0, 8), {}]), 'string');
  for (const change of [{ previewDigest: '' }, { blockers: ['下游不可用'] }, { items: undefined },
    { items: [...preview.items.slice(0, 8), { ...item, handlerAssignmentId: null }] }, { disabledModules: undefined }])
    assert.equal(typeof close({ ...preview, ...change }), 'string');
  assert.equal(completePreview({ ...preview, items: [item, item] }), false);
  assert.equal(completePreview({ ...preview, items: [{ ...item, objectDigest: null }] }), false);
  assert.equal(typeof close({ ...preview, items: [] }, []), 'object');
  assert.equal(typeof close(preview, choices, ' '), 'string');
  assert.equal(typeof close(preview, choices, 'x'.repeat(201)), 'string');
});

test('A25: explicit resolution and successful transfer only, no invented handler or transfer', () => {
  const choice = { decision: 'RESOLVED', resolutionRef: '核实-12' };
  assert.equal(selection(item, choice), undefined);
  const draft = { ...item, objectType: 'DRAFT', decisionOptions: ['RESOLVED'] };
  assert.equal(selection(draft, choice).resolutionRef, '核实-12');
  assert.equal(selection(draft, { ...choice, resolutionRef: ' ' }), undefined);
  const transfer = { ...item, decisionOptions: ['TRANSFERRED'] };
  assert.equal(selection(transfer, { decision: 'TRANSFERRED' }), undefined);
  assert.equal(selection({ ...transfer, caseId: 9 }, { decision: 'TRANSFERRED' }).caseId, 9);
  assert.equal(access(job, grant, 'opening:close').close, false);
  assert.equal(access(job, grant, 'opening:query').list, false);
  assert.equal(access(job, { ...grant, validUntil: '2020-01-01' }).list, false);
  assert.equal(access({ ...job, allowedActions: [] }).list, false);
  assert.equal(access({ ...job, confidential: true }).close, false);
});

test('A26: reopen only closed period with available seat; old application cannot start new work', () => {
  const reopen = opening => lifecycleBody(opening, access(opening), 'reopen', '补招', 'request');
  const closed = { ...job, intakeStatus: 'CLOSED' };
  const owner = { ...grant, roleCode: 'R04', actions: [...actions, 'APPLICATION_READ', 'INTERVIEW_SCHEDULE',
    'OFFER_CREATE', 'OFFER_READ', 'SALARY_WRITE'] };
  const company = { companyId: 1, departmentIds: [2], assignments: [owner] };
  for (const domain of [offerAccess(company, 8), interviewAccess(company, 8)]) {
    assert.ok(domain.owns(job));
    assert.ok(!domain.owns(closed));
  }
  assert.equal(typeof reopen(job), 'string');
  assert.equal(typeof reopen({ ...closed, availableCount: 0 }), 'string');
  assert.deepEqual(reopen(closed), { openingId: 7, expectedVersion: 4, periodId: 22, reason: '补招', requestId: 'request' });
  const row = { closedPeriod: true, applicationId: 56, openingId: 7, flowVersion: 2, version: 7, visitId: 1, stage: 'ROUND',
    paused: false, targets: [{ targetStage: 'NEXT', reasons: [] }], canAdvance: true,
    allowedActions: ['APPLICATION_PAUSE','APPLICATION_RETURN_STAGE','APPLICATION_CASE_CREATE','APPLICATION_WITHDRAW'] };
  const board = { openingId: 7, advance: true, returnStage: true, pause: true, withdraw: true, create: true };
  assert.equal(canAdvance(board, row), false);
  assert.equal(caseSource(board, row), undefined);
  assert.equal(actionKey(board, row, 'RETURN'), undefined);
  assert.equal(actionKey(board, row, 'PAUSE'), undefined);
  assert.equal(actionKey(board, row, 'WITHDRAW').visitId, 1);
});

test('A43: disposition commands bind original period and item version with role and server capability gates', () => {
  const row = { dispositionId: 7, periodId: 11, status: 'PENDING', version: 2, canResolve: true, canReassign: true,
    handlerAssignmentId: 8, nextHandlerAssignmentId: 12 };
  const resolve = (record, proof) => lifecycleBody(job, access(), 'resolveDisposition', '核对', 'id', record, proof);
  assert.deepEqual(resolve(row, ' R-1 '), { dispositionId: 7, periodId: 11, openingId: 7, expectedVersion: 2,
    requestId: 'id', reason: '核对', resolutionRef: 'R-1' });
  for (const invalid of [' ', 'https://example.org', 'x'.repeat(121)]) assert.equal(typeof resolve(row, invalid), 'string');
  for (const patch of [{ canResolve: false }, { status: 'RESOLVED' }, { periodId: 0 }])
    assert.equal(typeof resolve({ ...row, ...patch }, 'ref'), 'string');
  assert.equal(canAct(access(job, { ...grant, roleCode: 'R04' }), 'reassignDisposition', row), false);
  assert.equal(canAct(access(), 'reassignDisposition', { ...row, nextHandlerAssignmentId: 8 }), false);
  assert.equal(lifecycleBody(job, access(), 'reassignDisposition', '交接', 'req', row).nextHandlerAssignmentId, 12);
});
