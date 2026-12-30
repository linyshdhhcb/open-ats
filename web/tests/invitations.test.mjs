import assert from 'node:assert/strict';
import test from 'node:test';
import { changeMeetings, prepareInvitations, retryKey } from '../src/views/interview/invitation-policy.ts';
import { consentChange, consentState } from '../src/utils/portal-consent-utils.ts';

test('T07 consent is per purpose, opt-in, and bound to that purpose’s own latest event and notice', () => {
  const profile = { history: [{ eventId: 88, action: 'GRANT' }], noticeVersion: 'TALENT-1',
    contactHistory: [], contactNoticeVersion: 'INTERVIEW-1' };
  assert.equal(consentState(profile, 'INTERVIEW_CONTACT').granted, false);
  assert.deepEqual(consentChange(profile, 'INTERVIEW_CONTACT'), {
    purpose: 'INTERVIEW_CONTACT', granted: true, expectedEvent: 0, noticeVersion: 'INTERVIEW-1',
  });
  profile.contactHistory = [{ eventId: 97, action: 'GRANT' }];
  assert.deepEqual(consentChange(profile, 'INTERVIEW_CONTACT'), {
    purpose: 'INTERVIEW_CONTACT', granted: false, expectedEvent: 97, noticeVersion: 'INTERVIEW-1',
  });
  profile.contactHistory.unshift({ eventId: 113, action: 'REVOKE' });
  assert.equal(consentState(profile, 'INTERVIEW_CONTACT').granted, false);
  assert.equal(consentChange(profile, 'TALENT').expectedEvent, 88);
  assert.throws(() => consentChange({ ...profile, contactHistory: undefined }, 'INTERVIEW_CONTACT'));
});

test('T07 select a meeting once even with several participants, retaining eligible selections across pages only', () => {
  const meeting = { interviewId: 3, currentVisit: true, canManage: true, attendance: 'INVITED' };
  const rows = [meeting, { ...meeting, participationId: 2 }, { ...meeting, interviewId: 4, canManage: false },
    { ...meeting, interviewId: 5, currentVisit: false }, { ...meeting, interviewId: 6, attendance: 'CANCELLED' },
    { ...meeting, interviewId: 7, attendance: 'PENDING' }];
  assert.deepEqual(changeMeetings([1], rows, true), [1, 3]);
  assert.deepEqual(changeMeetings([1, 3], rows, false), [1]);
  assert.equal(changeMeetings(Array.from({ length: 100 }, (_, i) => 30 + i), rows, true), undefined);
});

test('T07 confirm the same ordered preview, retaining redacted exclusions and dropping display data', () => {
  const ready = { interviewId: 4, status: 'READY', snapshot: 'snapshot', recipient: 'x***@e***' };
  const excluded = { status: 'EXCLUDED', exclusion: 'UNAVAILABLE' };
  const duplicate = { ...ready, interviewId: 2, status: 'ACCEPTED', duplicate: true };
  const preview = { templateVersion: 'INTERVIEW_V1', items: [ready, excluded, duplicate] };
  assert.deepEqual(prepareInvitations(6, [4, 1, 2], preview, 'id'), {
    companyId: 6, templateVersion: 'INTERVIEW_V1', requestId: 'id',
    items: [{ interviewId: 4, snapshot: 'snapshot' }, { interviewId: 1 }, { interviewId: 2, snapshot: 'snapshot' }],
  });
  for (const invalid of [[4], [4, 1, 4], [2, 1, 4]]) {
    assert.equal(prepareInvitations(6, invalid, preview, 'id'), undefined);
  }
  assert.equal(prepareInvitations(6, [1], { ...preview, items: [excluded] }, 'id'), undefined);
});

test('T07 only an explicitly rejected and re-authorised attempt can be retried', () => {
  const rejected = { status: 'FAILED', canRetry: true, itemId: 9, attempt: 2 };
  assert.deepEqual(retryKey(rejected), { itemId: 9, attempt: 2 });
  for (const status of ['ACCEPTED', 'UNKNOWN', 'DELIVERED', 'QUEUED', 'SENDING', 'INVALID', 'EXCLUDED']) {
    assert.equal(retryKey({ ...rejected, status }), undefined);
  }
  for (const changes of [{ canRetry: false }, { attempt: undefined }, { exclusion: 'CHANGED' }]) {
    assert.equal(retryKey({ ...rejected, ...changes }), undefined);
  }
});
