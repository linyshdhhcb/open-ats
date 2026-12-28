import test from 'node:test';
import assert from 'node:assert/strict';
import { balanced, pendingNotice, capacityBody, canManageSeat } from '../src/views/opening/opening-policy.ts';
import { availableSeat } from '../src/views/offer/offer-policy.ts';

const actions = ['OPENING_READ', 'OPENING_FREEZE_SEAT', 'OPENING_UNFREEZE_SEAT', 'OPENING_CLOSE'];
const owner = { assignmentId: 7, employeeId: 3, companyId: 1, departmentId: 2, roleCode: 'R04', status: 'ACTIVE', actions };
const company = { companyId: 1, departmentIds: [2], assignments: [owner] };
const seat = { seatId: 10, version: 4, groupCode: 'IDLE', status: 'OPEN', available: true, frozen: false, anomaly: false };
const opening = { companyId: 1, openingId: 8, periodId: 9, version: 5, departmentId: 2, ownerEmployeeId: 3,
  ownerAssignmentId: 7, intakeStatus: 'ACCEPTING', allowedActions: actions, seats: [seat],
  seatCount: 1, idleCount: 1, effectiveCount: 1, availableCount: 1, waitingResponseCount: 0, pendingArrivalCount: 0,
  pendingReleaseCount: 0, arrivedCount: 0, frozenCount: 0, fullNoticeStatus: 'NONE' };
const full = { ...opening, seats: [{ ...seat, available: false, groupCode: 'ARRIVED', status: 'FILLED' }],
  arrivedCount: 1, idleCount: 0, availableCount: 0, fullNoticeStatus: 'PENDING', fullFactId: 50 };
const manage = (row, action = 'freezeSeat', reason = ' 核实 ') => capacityBody(company, 3, row, action, 10, reason, 'req');

test('A15: fixed period and seat versions, unfreeze requires matching active freeze ID, independent trimmed reason', () => {
  const body = { openingId: 8, periodId: 9, seatId: 10, expectedVersion: 5, expectedSeatVersion: 4, reason: '核实', requestId: 'req' };
  assert.deepEqual(manage(opening), body);
  const frozen = { ...seat, available: false, frozen: true, freezeId: 11, version: 5 };
  const after = { ...opening, seats: [frozen], frozenCount: 1, availableCount: 0 };
  assert.deepEqual(manage(after, 'unfreezeSeat', ' 复核 '), { ...body, expectedSeatVersion: 5, reason: '复核', freezeId: 11 });
  assert.equal(typeof manage({ ...after, seats: [{ ...frozen, freezeId: undefined }] }, 'unfreezeSeat'), 'string');
  for (const reason of [' ', 'x'.repeat(201)]) assert.equal(typeof manage(after, 'unfreezeSeat', reason), 'string');
  assert.equal(typeof manage(after), 'string');
  assert.equal(typeof manage({ ...opening, seats: [{ ...seat, anomaly: true }] }), 'string');
  assert.equal(typeof manage(full), 'string');
  assert.equal(typeof manage({ ...full, seats: [{ ...full.seats[0], frozen: true, freezeId: 11 }] }, 'unfreezeSeat'), 'object');
  assert.equal(typeof manage({ ...opening, seats: [{ ...seat, groupCode: 'WAIT_RESPONSE', status: 'OCCUPIED', available: false }] }), 'object');
  assert.equal(availableSeat(seat), true);
  for (const patch of [{ frozen: true }, { anomaly: true }, { available: false }, { groupCode: 'PENDING_RELEASE' }, { frozen: undefined }])
    assert.equal(availableSeat({ ...seat, ...patch }), false);
});

test('A16/A17: five groups count once, no capacity is not full, missing or contradictory facts never create reminders', () => {
  const three = { ...opening, effectiveCount: 3, pendingArrivalCount: 1, arrivedCount: 1, availableCount: 0, frozenCount: 1 };
  assert.ok(balanced(three));
  assert.ok(!balanced({ ...three, idleCount: 2 }));
  for (const row of [three, { ...opening, frozenCount: 1, availableCount: 0 }, { ...full, effectiveCount: 0, arrivedCount: 0 },
    { ...full, pendingReleaseCount: 1 }]) assert.equal(pendingNotice({ ...row, fullNoticeStatus: 'PENDING' }), false);
  assert.ok(pendingNotice(full));
});

test('A38: acknowledgement is scoped to fact and period, stale or ineligible actors and invalidated facts are denied', () => {
  assert.deepEqual(manage(full, 'ackFullNotice'), { openingId: 8, periodId: 9, fullFactId: 50, expectedVersion: 5, requestId: 'req' });
  for (const patch of [{ seatCount: 3 }, { fullNoticeStatus: 'HANDLED' }, { fullNoticeStatus: 'INVALID' }, { fullFactId: undefined },
    { seats: [{ ...full.seats[0], anomaly: true }] }, { allowedActions: [] }, { ownerAssignmentId: 12 }, { confidential: true }])
    assert.equal(typeof manage({ ...full, ...patch }, 'ackFullNotice'), 'string');
  for (const patch of [{ status: 'INACTIVE' }, { companyId: 2 }, { validUntil: '2020-01-01' }, { actions: ['OPENING_READ'] }]) {
    const restricted = { ...company, assignments: [{ ...owner, ...patch }] };
    assert.equal(canManageSeat(restricted, 3, opening, 'freezeSeat', 10), false);
    assert.equal(canManageSeat(restricted, 3, full, 'ackFullNotice'), false);
  }
});
