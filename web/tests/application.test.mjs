import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { registrationBody, resumeAccess } from '../src/views/candidate/resume-policy.ts';

const grant = {
  roleCode: 'R04', companyId: 7, employeeId: 11, departmentId: 21, assignmentId: 22, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_REGISTER', 'RESUME_READ', 'RESUME_REUSE'], fields: ['CONTACT'],
};
const opening = { flowVersion: 1, intakeStatus: 'ACCEPTING', companyId: 7, departmentId: 21, ownerEmployeeId: 11, ownerAssignmentId: 22 };
const company = (...assignments) => ({ companyId: 7, departmentIds: [21], assignments });
const all = resumeAccess(company(grant), 11, opening, true, true);
const denied = { register: false, read: false, reuse: false, contact: false };

test('only the active R04 opening owner can handle resumes', () => {
  assert.deepEqual(all, { register: true, read: true, reuse: true, contact: true });
  for (const change of [
    { roleCode: 'R03' }, { employeeId: 23 }, { companyId: 8 }, { departmentId: 3 },
    { status: 'EXPIRED' }, { status: 'REVOKED' }, { assignmentId: 33 }, { actions: grant.actions.slice(1) },
  ]) assert.deepEqual(resumeAccess(company({ ...grant, ...change }), 11, opening, true, true), denied);
  assert.deepEqual(resumeAccess(company(grant), 11, { ...opening, ownerEmployeeId: 13 }, true, true), denied);
});

test('separate read, register, reuse and contact grants cannot be combined', () => {
  const other = { ...grant, assignmentId: 55 };
  const write = { ...grant, actions: ['OPENING_READ', 'APPLICATION_REGISTER'] };
  assert.deepEqual(resumeAccess(company(write, other), 11, opening, true, true), { ...denied, register: true });
  assert.deepEqual(resumeAccess(company(grant), 11, opening, false, true), { ...denied, register: true });
  assert.deepEqual(resumeAccess(company(grant), 11, opening, true, false), { ...denied, read: true, contact: true });
  assert.deepEqual(resumeAccess(company({ ...grant, fields: [], actions: grant.actions.slice(0, -1) }, other),
    11, opening, true, true), { ...denied, register: true, read: true });
});

const draft = {
  name: '示例甲', email: 'test@example.invalid', phone: '', resumeText: '测试正文', evidenceRef: 'REF-1',
  intentConfirmed: true, precision: 'DATE', appliedDate: '2025-02-01', time: '00:02:03', sourceCode: 'EVENT',
};
const now = Date.parse('2025-01-31T16:05:00Z');
const build = (change, previous, access = all) => registrationBody({ ...draft, ...change }, 14, access, previous, 'original', now);
const previous = { name: draft.name, openingId: 14, applicationId: 82 };

test('manual entry sends an allowlisted payload, preserves date precision and converts Shanghai midnight', () => {
  const data = build({ candidateId: 1, resumeId: 2, reuseApplicationId: 3 });
  assert.deepEqual(data, {
    openingId: 14, name: draft.name, email: draft.email, resumeText: draft.resumeText, evidenceRef: draft.evidenceRef,
    sourceCode: 'EVENT', intentConfirmed: true, precision: 'DATE', appliedDate: draft.appliedDate, requestId: 'original',
  });
  assert.equal(build({ precision: 'INSTANT' }).appliedAt, '2025-01-31T16:02:03.000Z');
  assert.equal(build({}, previous).reuseApplicationId, 82);
});

test('rejects missing intent, incomplete contact, future dates and out-of-scope reuse', () => {
  for (const change of [
    { email: '' }, { name: ' ' }, { intentConfirmed: false }, { evidenceRef: ' ' }, { sourceCode: 'OTHER' },
    { precision: 'INSTANT', time: '24:00:00' }, { appliedDate: '2025-02-02' }, { appliedDate: '2024-02-31' },
    { resumeText: 'x'.repeat(10001) },
  ]) assert.equal(typeof build(change), 'string');
  assert.equal(typeof build({}, undefined, denied), 'string');
  assert.equal(typeof build({}, previous, { ...all, reuse: false }), 'string');
  assert.equal(typeof build({}, { ...previous, openingId: 15 }), 'string');
  assert.equal(typeof build({ name: '示例乙' }, previous), 'string');
});

test('T04 routes keep list scoped to opening and accept identical registration retries', async t => {
  const stub = 'export const getRequest = url => ["GET", url]; export const postRequest = (url, data) => ["POST", url, data];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { applicationApi } = await import('../src/api/application/application-api.ts');
  const page = { openingId: 14, pageNum: 1, pageSize: 10 };
  assert.deepEqual(applicationApi.resumes(page), ['POST', '/application/resumes', page]);
  assert.deepEqual(applicationApi.detail(82), ['GET', '/application/detail/82']);
  const data = build({}, previous);
  for (let i = 0; i < 2; i++) assert.deepEqual(applicationApi.register(data), ['POST', '/application/register', data]);
});

test('PDF alone or with Markdown requires contact access and preserves the exact upload reference', () => {
  const assetId = '4ea7150d-aacc-42cf-8c2c-10af498700e6';
  assert.equal(build({ assetId, resumeText: '' }).assetId, assetId);
  assert.equal(build({ assetId, bodyFormat: 'MARKDOWN' }).bodyFormat, 'MARKDOWN');
  assert.equal(typeof build({ assetId }, undefined, { ...all, contact: false }), 'string');
  assert.equal(typeof build({ resumeText: '  ' }), 'string');
});
