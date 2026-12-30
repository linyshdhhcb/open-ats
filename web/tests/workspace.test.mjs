import assert from 'node:assert/strict';
import test from 'node:test';
import { beijingMinute, canManage, deadlineInstant, workAgenda, workLocation, workMessageKey, workRange } from '../src/utils/workspace-utils.ts';

const item = { companyId: 8, itemKey: 'ASSESS-1', canAct: true, candidateName: 'Applicant', applicationId: 40, taskId: 1 };

test('T05 opens the original page with a lookup key, never with names, scores or business IDs', () => {
  for (const [kind, path] of Object.entries({
    SCREENING: '/application', SUPPLEMENT: '/application', INTERVIEW: '/interview',
    REVIEW: '/interview', OFFER: '/offer', ARRIVAL: '/offer',
  })) {
    assert.deepEqual(workLocation({ ...item, kind }), { path, query: { work: 'ASSESS-1', company: '8' } });
    assert.equal(workLocation({ ...item, kind, canAct: false }), undefined);
  }
  assert.equal(workLocation({ ...item, kind: 'INTERVIEW', canAct: false, interviewId: 4 }).path, '/interview');
  assert.equal(workLocation({ ...item, kind: 'CANCEL' }), undefined);
});

test('T05 the same Beijing day covers list filters, appointment times and due times at UTC boundaries', () => {
  const range = workRange(['2028-02-29', '2028-02-29']);
  assert.deepEqual(range, { from: '2028-02-28T16:00:00.000Z', to: '2028-02-29T16:00:00.000Z' });
  assert.deepEqual(workRange(), {});
  const meeting = { scheduledAt: range.from, dueAt: range.to };
  const followUp = { dueAt: '2028-02-29T15:59:59Z' };
  const later = { dueAt: range.to };
  const calendar = workAgenda([meeting, followUp, later, item]);
  assert.deepEqual([...calendar], [['2028-02-29', [meeting, followUp]], ['2028-03-01', [later]]]);
});

test('T06 only another active owner on an authorised team row can be reminded or given a deadline', () => {
  const row = { ownerId: 7, status: 'PENDING', canAct: false, canRemind: true, canSetDeadline: true };
  for (const action of ['remind', 'deadline']) {
    assert.equal(canManage(row, action, 'TEAM', 5, true), true);
    assert.equal(canManage(row, action, 'MINE', 5, true), false);
    assert.equal(canManage(row, action, 'TEAM', 7, true), false);
    assert.equal(canManage(row, action, 'TEAM', 5, false), false);
    assert.equal(canManage({ ...row, status: 'DONE' }, action, 'TEAM', 5, true), false);
    assert.equal(canManage({ ...row, canRemind: false, canSetDeadline: false }, action, 'TEAM', 5, true), false);
  }
  assert.equal(canManage({ ...row, canSetDeadline: false }, 'deadline', 'TEAM', 5, true), false);
});

test('T06 deadlines respect Beijing weekdays, minutes and the inclusive closing time regardless of the browser time zone', () => {
  const now = Date.parse('2028-02-28T04:00:00Z');
  assert.equal(deadlineInstant('2028-02-29 09:00', now), '2028-02-29T01:00:00.000Z');
  assert.equal(deadlineInstant('2028-02-29 18:00', now), '2028-02-29T10:00:00.000Z');
  assert.equal(beijingMinute('2028-02-29T10:00:00.001Z'), '2028-02-29 18:00');
  for (const time of ['2028-02-28 12:00', '2028-02-29 08:59', '2028-02-29 18:01', '2028-02-30 10:30', '2028-03-04 12:00', undefined]) {
    assert.equal(deadlineInstant(time, now), undefined);
  }
});

test('T06 ordinary inbox messages do not grant task navigation', () => {
  const row = { messageType: 1, dataId: 'SCREENING-13', workCompanyId: 8 };
  assert.deepEqual(workMessageKey(row), { companyId: 8, itemKey: 'SCREENING-13' });
  for (const change of [{ messageType: 2 }, { dataId: null }, { workCompanyId: undefined }, { workCompanyId: -1 }]) {
    assert.equal(workMessageKey({ ...row, ...change }), undefined);
  }
});
