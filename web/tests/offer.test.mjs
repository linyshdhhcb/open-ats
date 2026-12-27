import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { offerAccess, quote, draftBody } from '../src/views/offer/offer-policy.ts';

const actions = ['OFFER_READ', 'OPENING_READ', 'APPLICATION_READ', 'OFFER_CREATE', 'SALARY_WRITE'];
const owner = { companyId: 9, departmentId: 5, assignmentId: 20, employeeId: 11, roleCode: 'R04', status: 'ACTIVE',
  fields: ['SALARY'], actions };
const access = (...assignments) => offerAccess({ companyId: 9, departmentIds: [5, 6], assignments }, 11);
const job = { openingId: 4, companyId: 9, ownerEmployeeId: 11, ownerAssignmentId: 20, departmentId: 5,
  seats: [{ seatId: 7, targetDate: '2027-01-10', status: 'OPEN' }, { seatId: 8, status: 'HELD' }] };
const card = { applicationId: 12, version: 5, stage: 'INTERVIEW', openingId: 4 };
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
  const expected = { ...terms, applicationId: 12, expectedVersion: 5, seatId: 7, requestId: 'a' };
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

test('draft routes use detail GET, list and create POST only', async t => {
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
  assert.equal(offerApi.detail(17), '/offer/detail/17');
});
