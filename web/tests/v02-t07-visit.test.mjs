import assert from 'node:assert/strict';
import test from 'node:test';
import { canAttend, canEvaluate, reviewer, resultBody } from '../src/views/interview/interview-policy.ts';
import { scheduleBody } from '../src/views/interview/schedule-policy.ts';
import { draftBody, issueBody } from '../src/views/offer/offer-policy.ts';
import { permitted } from '../src/views/offer/work-policy.ts';

const card = { openingId: 7, applicationId: 12, flowVersion: 2, visitId: 501, version: 8, stage: 'FINAL_REVIEW' };
const slot = { zoneId: 'Asia/Shanghai', startLocal: '2030-08-01T09:00:00', endLocal: '2030-08-01T10:00:00',
  startOffset: '', endOffset: '', location: 'A' };
const job = { openingId: 7, flowVersion: 3, seats: [{ seatId: 1, status: 'OPEN', groupCode: 'IDLE', available: true, frozen: false, anomaly: false }] };
const terms = { amount: '100', currency: 'CNY', period: 'MONTH' };
const schedule = row => scheduleBody(slot, { ...row, eligibleFor: 'SCHEDULE' }, 7, 6, 'schedule');
const draft = row => draftBody({ owns: () => true }, job, { ...row, eligibleFor: 'DRAFT' }, 1, terms, 'draft');

test('A09: appointments and drafts use the application visit, not the currently bound job version', () => {
  for (const command of [schedule, draft]) {
    const first = command(card);
    const second = command({ ...card, visitId: 503, version: 10 });
    assert.equal(first.flowVersion, 2);
    assert.equal(first.visitId, 501);
    assert.equal(first.expectedVersion, 8);
    assert.equal(second.flowVersion, 2);
    assert.equal(second.visitId, 503);
    assert.equal(second.expectedVersion, 10);
    assert.equal('eligibleFor' in first, false);
    assert.deepEqual(first, command(card));
    for (const change of [{ visitId: 0 }, { visitId: undefined }, { visitId: -1 }, { flowVersion: 0 },
      { flowVersion: undefined }, { applicationId: 0 }, { version: undefined }, { version: -1 }, { openingId: 8 }]) assert.equal(typeof command({ ...card, ...change }), 'string');
  }
});

test('A09: a historical interview remains identifiable but blocks attendance and evaluation writes', () => {
  const access = { employeeId: 6, review: true, reviewerAttendance: true };
  const interview = { ...card, currentVisit: true, participationId: 10, canAttend: true, canEvaluate: true,
    interviewerEmployeeId: 6, attendance: 'PENDING', evaluated: false };
  assert.equal(canAttend(access, interview), true);
  assert.equal(canEvaluate(access, { ...interview, attendance: 'PRESENT' }), true);
  for (const change of [{ currentVisit: false }, { currentVisit: undefined }, { visitId: null }, { flowVersion: 0 }]) {
    const old = { ...interview, ...change };
    assert.equal(reviewer(access, old), true);
    assert.equal(canAttend(access, old), false);
    assert.equal(canEvaluate(access, { ...old, attendance: 'PRESENT' }), false);
    assert.equal(typeof resultBody(access, old, 'ABSENT', '', 'r'), 'string');
    assert.equal(typeof resultBody(access, { ...old, attendance: 'PRESENT' }, 'EVALUATION', '通过', 'r'), 'string');
  }
});

test('A10: old drafts cannot issue; once issued the occupation governs response, release and arrival', () => {
  const offer = { ...card, offerId: 4, status: 'DRAFT', contentVersion: 1, currentVisit: true,
    canIssue: true, ruleMatched: true, ruleVersion: 'r2', termsChanged: false };
  assert.ok(issueBody({ issue: true }, offer, 'issue'));
  for (const change of [{ currentVisit: false }, { currentVisit: undefined }, { visitId: 0 }, { canIssue: false }])
    assert.equal(issueBody({ issue: true }, { ...offer, ...change }, 'issue'), undefined);
  const issued = { ...offer, issueSeq: 2, occupationId: 50, currentVisit: false, status: 'ISSUED', canRespond: true };
  const accepted = { ...issued, status: 'ACCEPTED', workStatus: 'PENDING_ARRIVAL', onboardingId: 60, canConfirmArrival: true };
  const rejected = { ...issued, status: 'REJECTED', workStatus: 'PENDING_RELEASE', responseId: 70, canRelease: true };
  for (const [action, row] of [['respondOffline', issued], ['confirmArrival', accepted], ['confirmRelease', rejected]]) {
    assert.equal(permitted(action, { [action]: true }, row), true);
    assert.equal(permitted(action, { [action]: false }, row), false);
    assert.equal(permitted(action, { [action]: true }, { ...row, occupationId: undefined }), false);
  }
});
