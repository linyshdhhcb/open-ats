import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import { workCommand, permitted, beijing } from '../src/views/offer/work-policy.ts';
import test from 'node:test';
import { termPayload, offerAccess, formatSalary, quote, draftBody, issueBody, canIssue, canReviseTerms } from '../src/views/offer/offer-policy.ts';

test('员工和候选人共用计薪周期展示', () => {
  assert.equal(formatSalary('12000.00', 'CNY', 'MONTH'), '12000.00 CNY / 月');
  assert.equal(formatSalary(144000, 'CNY', 'YEAR'), '144000 CNY / 年');
  assert.equal(formatSalary(12000, 'CNY'), '12000 CNY');
});

const actions = ['OFFER_READ', 'OPENING_READ', 'APPLICATION_READ', 'OFFER_CREATE', 'SALARY_WRITE'];
const owner = { companyId: 9, departmentId: 5, assignmentId: 20, employeeId: 11, roleCode: 'R04', status: 'ACTIVE',
  fields: ['SALARY'], actions };
const access = (...assignments) => offerAccess({ companyId: 9, departmentIds: [5, 6], assignments }, 11);
const job = { openingId: 4, companyId: 9, ownerEmployeeId: 11, ownerAssignmentId: 20, departmentId: 5,
  seats: [{ seatId: 7, targetDate: '2027-01-10', status: 'OPEN', groupCode: 'IDLE', available: true, frozen: false, anomaly: false }, { seatId: 8, status: 'HELD' }] };
const card = { flowVersion: 1, visitId: 22, eligibleFor: 'DRAFT', applicationId: 12, version: 5, stage: 'INTERVIEW', openingId: 4 };
const terms = { currency: 'USD', period: 'YEAR', amount: '12345.60' };
const create = (changes = {}) => draftBody(access(owner), job, card, 7, { ...terms, ...changes }, 'a');

test('creation requires all actions on the current owner grant', () => {
  assert.ok(access(owner).owns(job));
  for (const change of [{ companyId: 8 }, { employeeId: 10 }, { assignmentId: 21 }, { departmentId: 6 },
    { status: 'REVOKED' }, { roleCode: 'R03' }, { roleCode: 'R09' }]) {
    assert.equal(access({ ...owner, ...change }).owns(job), false);
  }
  for (const action of actions) {
    const split = access({ ...owner, actions: actions.filter(a => a !== action) }, { ...owner, assignmentId: 21, actions: [action] });
    assert.equal(split.owns(job), false);
  }
});

test('a salary writer without read rights cannot see amounts, readers cannot create', () => {
  const writer = access({ ...owner, fields: [] });
  assert.equal(writer.owns(job), true);
  assert.equal(quote(writer, terms), '金额不可见');
  const reader = access({ ...owner, actions: ['OFFER_READ'] });
  assert.equal(reader.create, false);
  assert.equal(quote(reader, terms), '12345.60 USD / 年');
  assert.equal(quote(reader, { ...terms, amount: undefined }), '金额不可见');
  assert.equal(typeof draftBody(reader, job, card, 7, terms, 'x'), 'string');
});

test('draft preserves original decimal, period and agreed day independently of target day', () => {
  const expected = { ...terms, flowVersion: 1, visitId: 22, applicationId: 12, expectedVersion: 5, seatId: 7, requestId: 'a' };
  assert.deepEqual(create({ agreedDate: null, ruleMatched: true }), expected);
  assert.deepEqual(create({ agreedDate: '2027-01-12' }), { ...expected, agreedDate: '2027-01-12' });
  assert.equal(create({ amount: '9999999999.99' }).amount, '9999999999.99');
  assert.equal(create({ amount: '0.01' }).amount, '0.01');
});

test('draft rejects cross-opening, non-interview, non-open seats and invalid terms', () => {
  for (const [entry, id] of [[card, 8], [card, 10], [{ ...card, openingId: 8 }, 7], [{ ...card, stage: 'SCREENING' }, 7]]) {
    assert.equal(typeof draftBody(access(owner), job, entry, id, terms, 'x'), 'string');
  }
  for (const change of [{ period: 'DAY' }, { currency: '12' }, { agreedDate: '2027-02-29' },
    ...['0', '0.00', '1.222', '1e7', '-34', '0004', '10000000000'].map(amount => ({ amount }))]) {
    assert.equal(typeof create(change), 'string');
  }
});

const issuer = { ...owner, actions: ['OFFER_READ', 'OFFER_ISSUE'], fields: [] };
const draft = { ...terms, flowVersion: 1, visitId: 22, currentVisit: true, offerId: 18, status: 'DRAFT', canIssue: true, version: 3, contentVersion: 2,
  ruleMatched: true, termsChanged: false, ruleVersion: 'r4' };

test('issue permission requires an active company grant with both actions and server eligibility', () => {
  for (const change of [{ roleCode: 'R03' }, { companyId: 1 }, { departmentId: 3 }, { employeeId: 8 },
    { status: 'REVOKED' }, { actions: ['OFFER_READ'] }, { actions: ['OFFER_ISSUE'] }]) {
    assert.equal(issueBody(access({ ...issuer, ...change }), draft, 'x'), undefined);
  }
  assert.equal(canIssue(access(owner, { ...issuer, actions: ['OFFER_ISSUE'] }), draft), false);
  assert.equal(canIssue(access(owner), draft), false);
});

test('issued or unavailable drafts and stale previews cannot be submitted', () => {
  for (const change of [{ status: 'ISSUED' }, { canIssue: false }, { canIssue: undefined }, { termsChanged: true },
    { ruleMatched: false }, { ruleVersion: ' ' }, { ruleVersion: null }]) {
    assert.equal(issueBody(access(issuer), { ...draft, ...change }, 'retry'), undefined);
  }
});

test('revising terms binds the current visit and the application and draft versions', () => {
  const target = { ...draft, applicationId: 21 };
  assert.equal(canReviseTerms(target, 4), true);
  for (const key of ['applicationId', 'visitId', 'flowVersion', 'version', 'contentVersion']) {
    for (const invalid of [undefined, 0, 1.5, -2]) assert.equal(canReviseTerms({ ...target, [key]: invalid }, 4), false);
  }
  assert.equal(canReviseTerms(target, undefined), false);
  assert.equal(canReviseTerms({ ...target, status: 'ISSUED' }, 4), false);
  assert.equal(canReviseTerms({ ...target, currentVisit: false }, 4), false);
});

test('issue does not require salary access and only sends confirmed versions and request identity', () => {
  assert.equal(quote(access(issuer), draft), '金额不可见');
  const payload = issueBody(access(issuer), { ...draft, occupationId: 99, approved: true }, 'req');
  assert.deepEqual(payload, { offerId: 18, expectedVersion: 3, contentVersion: 2, ruleVersion: 'r4', requestId: 'req' });
  assert.deepEqual(issueBody(access(issuer), draft, 'req'), payload);
});

test('offer routes use detail GET and list, create and issue POST', async t => {
  const stub = 'export const postRequest = (url, data) => [url, data]; export const getRequest = url => url;';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { offerApi } = await import('../src/api/offer/offer-api.ts');
  const query = { companyId: 9, pageNum: 1, pageSize: 10 };
  assert.deepEqual(offerApi.queryPage(query), ['/offer/queryPage', query]);
  assert.deepEqual(offerApi.create(create()), ['/offer/create', create()]);
  const body = issueBody(access(issuer), draft, 'a');
  assert.deepEqual(offerApi.issue(body), ['/offer/issue', body]);
  for (const action of ['respondOffline', 'reassign', 'confirmRelease', 'confirmArrival']) {
    assert.deepEqual(offerApi[action](body), ['/offer/' + action, body]);
  }
  assert.equal(offerApi.detail(17), '/offer/detail/17');
});

const hr = access({ ...owner, actions: ['OFFER_READ', 'OFFER_RESPOND', 'OFFER_RELEASE', 'OFFER_ARRIVAL'], fields: [] });
const manager = access({ ...owner, roleCode: 'R03', actions: ['OFFER_REASSIGN'] });
const issued = { offerId: 4, issueSeq: 3, version: 2, contentVersion: 1, occupationId: 35, status: 'ISSUED', canRespond: true,
  issuedAt: '2026-06-01T15:00:00Z', amount: '3500.00' };
const rejected = { ...issued, status: 'REJECTED', workStatus: 'PENDING_RELEASE', version: 3, responseId: 12,
  canReassign: true, canRelease: true, handlerEmployeeId: 112, handlerAssignmentId: 29 };
const accepted = { ...issued, status: 'ACCEPTED', workStatus: 'PENDING_ARRIVAL', version: 3, responseId: 12,
  canConfirmArrival: true, onboardingId: 66, plannedDate: '2026-06-05' };
const form = { evidence: '  fixture  ', respondedAt: '2026-06-02 00:30:00', decision: 'ACCEPT', revoked: true,
  employee: '123', actualDate: '2026-06-02', approval: true, amount: '300.00' };
const now = Date.parse('2026-06-01T17:00:00Z');
const command = (action, row, fields = {}, who = hr) => workCommand(action, who, row, { ...form, ...fields }, 'request', now);
const base = { offerId: 4, expectedVersion: 3, contentVersion: 1, occupationId: 35, requestId: 'request', evidence: 'fixture' };

test('only explicitly assigned managers can reassign pending release, with no salary access', () => {
  assert.ok(manager.read && manager.reassign && !manager.salary && !manager.create && !manager.issue);
  assert.deepEqual(command('reassign', rejected, {}, manager).body, { ...base, previousAssignmentId: 29, responseId: 12, newEmployeeId: 123 });
  for (const employee of ['112', '-3', '1e2', '0', '9007199254740992']) {
    assert.equal(typeof command('reassign', rejected, { employee }, manager), 'string');
  }
  assert.equal(permitted('reassign', hr, rejected), false);
  assert.equal(permitted('reassign', manager, { ...rejected, canReassign: false }), false);
  assert.equal(permitted('confirmRelease', manager, rejected), false);
  assert.equal(access({ ...owner, roleCode: 'R04', actions: ['OFFER_REASSIGN'] }).read, false);
});

test('offline response binds the issued round and local wall time and discards unrelated fields', () => {
  assert.equal(beijing(now), '2026-06-02 01:00:00');
  for (const decision of ['ACCEPT', 'REJECT']) {
    assert.deepEqual(command('respondOffline', issued, { decision }).body,
      { ...base, expectedVersion: 2, issueSeq: 3, respondedAt: '2026-06-01T16:30:00.000Z', decision });
  }
  for (const issueSeq of [undefined, null, 0, -1, 1.5, '3']) {
    assert.equal(permitted('respondOffline', hr, { ...issued, issueSeq }), false);
    assert.equal(typeof command('respondOffline', { ...issued, issueSeq }), 'string');
  }
  for (const respondedAt of ['2026-06-01 22:59:59', '2026-06-02 01:00:01', '2026-02-30 00:00:00', '']) {
    assert.equal(typeof command('respondOffline', issued, { respondedAt }), 'string');
  }
  assert.equal(typeof command('respondOffline', issued, { decision: undefined }), 'string');
  assert.equal(permitted('respondOffline', hr, rejected), false);
  assert.equal(permitted('respondOffline', hr, accepted), false);
});

test('release requires the refusal, original occupation and explicit revocation verification', () => {
  assert.deepEqual(command('confirmRelease', rejected).body, { ...base, responseId: 12, revoked: true });
  assert.equal(typeof command('confirmRelease', rejected, { revoked: false }), 'string');
  for (const change of [{ workStatus: 'RELEASED' }, { occupationId: undefined }, { responseId: undefined }, { canRelease: false }]) {
    assert.equal(typeof command('confirmRelease', { ...rejected, ...change }), 'string');
  }
});

test('arrival is calendar based, never defaults to plan and only pending HR actions can fill', () => {
  assert.deepEqual(command('confirmArrival', accepted).body, { ...base, onboardingId: 66, actualDate: '2026-06-02' });
  for (const actualDate of [undefined, '', '2026-02-30', '2026-06-03']) {
    assert.equal(typeof command('confirmArrival', accepted, { actualDate }), 'string');
  }
  assert.equal(permitted('confirmArrival', hr, { ...accepted, workStatus: 'ARRIVED' }), false);
  assert.equal(permitted('confirmArrival', hr, rejected), false);
});

test('separate actions require a live grant with read on the same assignment and evidence', () => {
  for (const [action, row, grant] of [['respondOffline', issued, 'OFFER_RESPOND'], ['confirmRelease', rejected, 'OFFER_RELEASE'],
    ['confirmArrival', accepted, 'OFFER_ARRIVAL']]) {
    assert.equal(permitted(action, access(issuer), row), false);
    assert.equal(permitted(action, access(owner, { ...owner, assignmentId: 42, actions: [grant] }), row), false);
    for (const change of [{ roleCode: 'R03' }, { status: 'REVOKED' }, { departmentId: 7 }, { companyId: 7 }]) {
      assert.equal(permitted(action, access({ ...owner, ...change, actions: ['OFFER_READ', grant] }), row), false);
    }
    for (const evidence of ['  ', 'a'.repeat(201)]) assert.equal(typeof command(action, row, { evidence }), 'string');
  }
});

test('offer terms pin revisions and exclude labels, internal flags and stale fields', () => {
  const item = { code: 'BONUS', enabled: true, kind: 'ITEM', period: 'YEAR', revision: 3, required: true, visible: true };
  const template = { code: 'JOB', enabled: true, kind: 'TEMPLATE', revision: 2, body: 'private' };
  const build = (value, selected = template) => termPayload([item, { ...item, code: 'OLD', enabled: false },
    { ...item, code: 'MONTHLY', period: 'MONTH' }], selected, 'JOB', 7,
    { BONUS: value, OLD: '7', MONTHLY: '5' }, 'eur', 'YEAR');
  for (const invalid of ['', '0.00', '-1', '1.234', '1e3']) assert.equal(build(invalid), undefined);
  assert.equal(build('23', { ...template, enabled: false }), undefined);
  assert.deepEqual(build('420.10'), { templateCode: 'JOB', templateRevision: 2, validDays: 7,
    items: [{ code: 'BONUS', revision: 3, amount: '420.10', period: 'YEAR', currency: 'EUR' }] });
});
