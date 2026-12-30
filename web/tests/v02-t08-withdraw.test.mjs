import test from 'node:test';
import assert from 'node:assert/strict';
import { actionKey, canAdvance, eliminateBody, intentEvidence, ownerBoard, reactivateBody, withdrawBody } from '../src/views/application/board-policy.ts';
import { workCommand, permitted } from '../src/views/offer/work-policy.ts';
import { receiptText } from '../src/utils/application-stage-utils.ts';

const grant = { employeeId: 22, assignmentId: 8, roleCode: 'R04', companyId: 2, departmentId: 9, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_WITHDRAW', 'APPLICATION_ELIMINATE'], fields: [] };
const company = { companyId: 2, departmentIds: [9], assignments: [grant] };
const job = { companyId: 2, openingId: 4, ownerEmployeeId: 22, ownerAssignmentId: 8, departmentId: 9 };
const access = ownerBoard(company, 22, job, true, false, false, true, false, true);
const row = { openingId: 4, applicationId: 55, stage: 'ROUND_TWO', flowVersion: 2, visitId: 110, version: 4,
  allowedActions: ['APPLICATION_WITHDRAW', 'APPLICATION_ELIMINATE'] };
const preview = { allowed: true, blockers: [], warnings: [], targets: [], withdrawalPending: false,
  reasons: [{ code: 'WITHDRAW', needsNote: false }] };
const time = '2024-01-02 11:00:00';
const make = (card, impact, note = '') => withdrawBody(access, card, impact, note, ' E-1 ', time, 'withdraw');

test('A11: explicit Beijing evidence must be real and not future dated; missing and excessive references fail', () => {
  const now = Date.parse('2024-01-02T03:00:00Z');
  assert.deepEqual(intentEvidence(' REF ', time, now), { verifiedAt: '2024-01-02T03:00:00.000Z', evidenceRef: 'REF' });
  for (const date of ['2023-02-29 08:00:00', '2024-01-02 11:00:01', '2023-05-10', ''])
    assert.equal(typeof intentEvidence('REF', date, now), 'string');
  for (const ref of [' ', 'x'.repeat(121)]) assert.equal(typeof intentEvidence(ref, time, now), 'string');
});

test('evidence identifiers share the DTO alphabet for withdrawal and reactivation', () => {
  const closed = { ...row, stage: 'ELIMINATED', terminalVisitId: 110, visitId: null, allowedActions: ['APPLICATION_REACTIVATE'] };
  const reopen = ref => reactivateBody({ ...access, reactivate: true }, closed,
    { ...preview, targets: [{ targetStage: 'ROUND_TWO' }] }, 'ROUND_TWO', ref, time, 'r');
  const withdraw = ref => withdrawBody(access, row, preview, '', ref, time, 'w');
  for (const build of [reopen, withdraw]) {
    for (const ref of ['证据９_甲.1-A', 'ü1', '١٢٣', 'Z'.repeat(120), 'a', '𐐀1'])
      assert.equal(build(ref).evidenceRef, ref);
    for (const ref of ['', '.编号', '_编号', '-编号', 'a/b', 'C:\\file', 'https://local', 'a b', 'a\nb', 'a#b',
      'A'.repeat(121), '𐐀'.repeat(61), '①', 'a🙂']) assert.equal(typeof build(ref), 'string');
  }
});

test('withdrawal and reactivation require their own menu and live assignment, not platform access alone', () => {
  const ended = { ...row, stage: 'ELIMINATED', visitId: null, terminalVisitId: row.visitId,
    allowedActions: ['APPLICATION_REACTIVATE'] };
  const assigned = { ...grant, actions: [...grant.actions, 'APPLICATION_REACTIVATE'] };
  const scope = { ...company, assignments: [assigned] };
  const menu = (reactivate, withdraw) => ownerBoard(scope, 22, job, true, true, true, true, reactivate, withdraw);
  assert.equal(actionKey(menu(false, true), ended, 'REACTIVATE'), undefined);
  assert.equal(actionKey(menu(true, false), row, 'WITHDRAW'), undefined);
  assert.equal(actionKey(menu(true, false), ended, 'REACTIVATE').visitId, 110);
  assert.equal(actionKey(menu(false, true), row, 'WITHDRAW').visitId, 110);
  for (const change of [{ validUntil: '2020-01-01T00:00:00Z' }, { validUntil: 'invalid' }, { roleCode: 'R02' },
    { status: 'REVOKED' }, { assignmentId: 17 }, { employeeId: 7 }]) {
    assert.equal(ownerBoard({ ...scope, assignments: [{ ...assigned, ...change }] }, 22, job,
      true, true, true, true, true, true), undefined);
  }
});

test('A11: ordinary withdrawals preserve the exact request and never bypass authorization or a blocking appointment', () => {
  const result = make(row, preview, '  本人确认  ');
  assert.deepEqual(result, { requestId: 'withdraw', applicationId: 55, expectedVersion: 4, visitId: 110,
    flowVersion: 2, reasonCode: 'WITHDRAW', reason: '本人确认', verifiedAt: '2024-01-02T03:00:00.000Z', evidenceRef: 'E-1' });
  assert.deepEqual(make(row, preview, '本人确认'), result);
  for (const change of [{ allowedActions: [] }, { withdrawalPending: true }, { stage: 'WITHDRAWN' }, { stage: 'ARRIVED' },
    { stage: 'REJECTED' }, { stage: 'ELIMINATED' }, { visitId: null }])
    assert.equal(actionKey(access, { ...row, ...change }, 'WITHDRAW'), undefined);
  assert.equal(actionKey({ ...access, withdraw: false }, row, 'WITHDRAW'), undefined);
  for (const change of [{ allowed: false }, { blockers: ['未结面试'] }, { reasons: [] }, { withdrawalPending: true }])
    assert.equal(typeof make(row, { ...preview, ...change }), 'string');
});

test('A11: use the server reason dictionary, require the other explanation and respect configured overrides', () => {
  const reasons = [{ code: 'OTHER', needsNote: true }, { code: 'NOT_MATCH', needsNote: false }];
  const impact = { ...preview, reasons };
  assert.equal(eliminateBody(access, row, impact, 'NOT_MATCH', 'r').reasonCode, 'NOT_MATCH');
  assert.equal(typeof eliminateBody(access, row, impact, 'OTHER', 'r'), 'string');
  assert.equal(eliminateBody(access, row, impact, 'OTHER', 'r', ' 补充 ').reason, '补充');
  assert.equal(typeof eliminateBody(access, row, { ...impact, reasons: [{ code: 'CUSTOM' }] }, 'OTHER', 'r', '说明'), 'string');
});

test('A11: an existing commitment keeps the visit pending and blocks a second command, acceptance and arrival', () => {
  for (const stage of ['WAIT_RESPONSE', 'PENDING_ARRIVAL']) {
    const card = { ...row, stage };
    const impact = { ...preview, withdrawalPending: true };
    assert.equal(make(card, impact).visitId, 110);
    assert.equal(typeof make(card, impact, '不应填写'), 'string');
    assert.equal(typeof make(card, preview), 'string');
    assert.equal(canAdvance({ ...access, advance: true }, { ...card, withdrawalPending: true }), false);
    assert.match(receiptText({ ...card, withdrawalPending: true }), /名额仍占用/);
  }
  const rates = { respondOffline: true, confirmArrival: true };
  const issued = { offerId: 15, issueSeq: 1, occupationId: 7, status: 'ISSUED', version: 3, contentVersion: 1, canRespond: true,
    issuedAt: '2024-01-01T00:00:00Z', withdrawalPending: true };
  const form = { decision: 'REJECT', respondedAt: time, evidence: 'R-9' };
  assert.equal(workCommand('respondOffline', rates, issued, form, 'r').body.decision, 'REJECT');
  assert.equal(typeof workCommand('respondOffline', rates, issued, { ...form, decision: 'ACCEPT' }, 'r'), 'string');
  const accepted = { ...issued, status: 'ACCEPTED', workStatus: 'PENDING_ARRIVAL', onboardingId: 8, canConfirmArrival: true };
  assert.equal(permitted('confirmArrival', rates, accepted), false);
  assert.equal(permitted('confirmArrival', rates, { ...accepted, withdrawalPending: false }), true);
});
