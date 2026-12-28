import test from 'node:test';
import assert from 'node:assert/strict';
import { caseAccess, correctionSummary, canReviewMetrics, proposal, options, correctionQuery, correctionBody, decisionBody, localTime } from '../src/views/application/case-policy.ts';

const board = { openingId: 7, cases: { correct: true, adjust: true, create: true, decide: true, register: true, contact: true } };
const access = caseAccess(board, () => true);
const card = { openingId: 7, version: 4, applicationId: 77, allowedActions: ['APPLICATION_CASE_CREATE'] };
const row = { caseId: 5, caseType: 'CORRECTION', sourceVersion: 4, targetOpeningVersion: 9, targetOpeningId: 7, version: 3,
  status: 'VERIFIED', createdByMe: false, allowedDecisions: ['CORRECT_EXISTING','CORRECT_NEW','ACCEPT_NEW','ACCEPT_EXISTING'],
  existing: [] };
const draft = { evidenceRef: '核实-1', decision: 'CORRECT_NEW' };
const material = { name: '测试', phone: '123', bodyFormat: 'MARKDOWN', resumeText: '新材料', sourceCode: 'UNKNOWN' };
const result = { blockers: [], impacts: [], previewDigest: 'preview', metrics: [{ openingId: 7, month: '2025-01', original: 1, revised: 2, delta: 1 }] };
const reviewed = { query: correctionQuery(access, 'TARGET', row, draft), result };
const submit = (detail = row, preview = reviewed, scope = access) => correctionBody(scope, 'TARGET', detail, draft, 'request', preview, material);

test('A21: separate correction proposal requires a short reference and original reason, timestamps interpreted in Beijing', () => {
  const create = reason => proposal(access, card, { openingId: 8, version: 2 }, 'DOC-1', 'id', 'CORRECTION', reason);
  assert.equal(typeof create(''), 'string');
  assert.equal(typeof create('x'.repeat(201)), 'string');
  assert.equal(create(' 申请核对 ').correctionReason, '申请核对');
  assert.equal(create('申请核对').caseType, 'CORRECTION');
  assert.equal(localTime('2025-02-02 10:30:00'), '2025-02-02T02:30:00.000Z');
  assert.equal(localTime('2025-02-29 10:30:00'), undefined);
  const corrected = { ...row, status: 'CORRECTED', canMetrics: true };
  assert.ok(canReviewMetrics(access, 'TARGET', corrected));
  assert.ok(!canReviewMetrics(access, 'SOURCE', corrected));
  assert.ok(!canReviewMetrics(access, 'TARGET', { ...corrected, canMetrics: false }));
  assert.ok(!canReviewMetrics({ ...access, adjust: false }, 'TARGET', corrected));
  assert.equal(submit().previewDigest, 'preview');
  assert.equal(submit().material.resumeText, '新材料');
  assert.equal(typeof decisionBody(access, 'TARGET', row, draft, 'request', material), 'string');
});

test('A22: preliminary query excludes materials; restricted role, self-denied server actions, blocking offers and missing facts fail closed', () => {
  assert.deepEqual(Object.keys(reviewed.query).sort(), ['caseId','decision','expectedVersion','openingId','side','sourceVersion','targetOpeningVersion']);
  assert.deepEqual(options(access, 'TARGET', row), ['CORRECT_NEW']);
  for (const name of ['caseDecision','correct','metricAdjust','register']) {
    const restricted = caseAccess(board, key => key !== 'application:' + name);
    assert.equal(typeof submit(row, reviewed, restricted), 'string');
  }
  for (const change of [{ previewDigest: '' }, { blockers: ['录用未决'] }, { impacts: undefined }, { metrics: [] }])
    assert.equal(typeof submit(row, { ...reviewed, result: { ...result, ...change } }), 'string');
  for (const change of [{ createdByMe: true }, { createdByMe: undefined }, { allowedDecisions: [] }, { caseType: 'TRANSFER' }, { status: 'CORRECTED' }, { status: 'PENDING' }])
    assert.equal(typeof submit({ ...row, ...change }), 'string');
});

test('A23/A41: existing submission never copied, changed endpoint, versions and concurrent revocation invalidate review', () => {
  const existing = { ...row, existing: [{ applicationId: 99, version: 14 }, { applicationId: 101, version: 11 }] };
  const link = { sameSubmission: true, decision: 'CORRECT_EXISTING', targetApplicationId: 99, evidenceRef: '核对' };
  const preview = { query: correctionQuery(access, 'TARGET', existing, link), result };
  const apply = d => correctionBody(access, 'TARGET', existing, d, 'request', preview, material);
  assert.equal(typeof apply({ ...link, sameSubmission: false }), 'string');
  assert.equal(typeof submit(existing), 'string');
  assert.equal(apply(link).targetVersion, 14);
  assert.ok(!('material' in apply(link)));
  assert.equal(typeof apply({ ...link, targetApplicationId: 101 }), 'string');
  for (const change of [{ caseId: 3 }, { sourceVersion: 5 }, { targetOpeningVersion: 13 }, { version: 4 },
    { targetOpeningId: 8 }, { status: 'REVOKED' }, { expiresAt: '2020-01-01T00:00:00Z' }])
    assert.equal(typeof submit({ ...row, ...change }), 'string');
});

test('A21: one February correction across both January rows, zero before approval and no invented month', () => {
  const rows = [7, 8].map(openingId => ({ openingId, month: '2025-01', correctionMonth: '2025-02', correctionCount: 1 }));
  assert.match(correctionSummary(rows, true), /预计更正归属月 2025-02 · 本事项计 1 次/);
  assert.match(correctionSummary(rows), /^更正归属月 2025-02 · 本事项计 1 次，替代应聘不计新增投递/);
  assert.match(correctionSummary([{ correctionMonth: null, correctionCount: 0 }]), /尚未生效，计 0 次/);
  assert.match(correctionSummary([rows[0], { ...rows[1], correctionCount: 0 }]), /待核实/);
});
