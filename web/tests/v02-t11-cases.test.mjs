import test from 'node:test';
import assert from 'node:assert/strict';
import { ownerBoard, sharedBoard } from '../src/views/application/board-policy.ts';
import { caseAccess, caseSource, proposal, options, decisionBody, inScope } from '../src/views/application/case-policy.ts';
import { materialBody } from '../src/views/candidate/resume-policy.ts';

const actions = ['APPLICATION_CASE_READ','APPLICATION_CASE_CREATE','APPLICATION_CASE_DECISION','OPENING_READ','APPLICATION_READ','RESUME_READ','APPLICATION_REGISTER'];
const grant = { employeeId: 33, assignmentId: 3, roleCode: 'R04', companyId: 1, departmentId: 2, actions, fields: ['CONTACT'], status: 'ACTIVE' };
const company = { companyId: 1, departmentIds: [2], assignments: [grant] };
const job = { openingId: 7, ownerEmployeeId: 33, ownerAssignmentId: 3, departmentId: 2, companyId: 1, intakeStatus: 'ACCEPTING' };
const board = ownerBoard(company, 33, job, true, false);
const access = caseAccess(board, () => true);
const card = { openingId: 7, version: 4, applicationId: 77, paused: true, allowedActions: actions, name: '仅原岗' };
const row = { caseId: 5, caseType: 'TRANSFER', sourceVersion: 4, targetOpeningVersion: 9, targetOpeningId: 7, version: 3,
  status: 'VERIFIED', allowedDecisions: ['ACCEPT_EXISTING','ACCEPT_NEW','REVOKE','REJECT','VERIFY','EXPIRE'],
  existing: [{ applicationId: 99, version: 14, stage: 'INTERVIEW' }] };
const now = Date.parse('2027-02-28T16:01:00Z');
const draft = { evidenceRef: '核实-1', decision: 'VERIFY', intentDate: '2027-03-01', precision: 'DATE', intentScope: 'TARGET_APPLICATION' };
const verify = (change, detail = row, scope = access, material) =>
  decisionBody(scope, 'TARGET', detail, { ...draft, ...change }, 'request', material, now);

test('A18: paused source submits only approved identifiers and evidence; same opening and shared users excluded', () => {
  const target = { openingId: 8, title: '目标', version: 6 };
  assert.deepEqual(proposal(access, card, target, ' 提议.1 ', 'id'), { caseType: 'TRANSFER', requestId: 'id', evidenceRef: '提议.1',
    sourceApplicationId: 77, sourceVersion: 4, targetOpeningId: 8, targetOpeningVersion: 6 });
  assert.equal(typeof proposal(access, card, { ...target, openingId: 7 }, '核实', 'id'), 'string');
  assert.equal(typeof proposal(access, card, target, 'https://example.org', 'id'), 'string');
  assert.equal(caseSource(access, { ...card, allowedActions: [] }), undefined);
  assert.equal(caseAccess(sharedBoard(7, [grant], true), () => true), undefined);
  assert.equal(caseAccess(board, p => p !== 'application:caseRead'), undefined);
  assert.equal(caseSource(caseAccess(board, p => p !== 'application:caseCreate'), card), undefined);
  assert.deepEqual(options(caseAccess(board, p => p !== 'application:caseDecision'), 'TARGET', row), []);
});

test('A18: intent day stays day only, exact time uses Beijing; invalid dates, missing purpose and future evidence denied', () => {
  const day = verify({ time: '00:00:59' });
  assert.equal(day.intentDate, '2027-03-01');
  assert.ok(!('intentAt' in day) && !('expiresAt' in day));
  assert.equal(verify({ precision: 'INSTANT', time: '00:00:59' }).intentAt, '2027-02-28T16:00:59.000Z');
  assert.equal(verify({ expires: '2027-03-02 00:00:00' }).expiresAt, '2027-03-01T16:00:00.000Z');
  for (const change of [{ intentScope: undefined }, { intentDate: '2027-02-29' }, { intentDate: '2027-03-02' },
    { precision: 'INSTANT', time: '00:01:01' }, { precision: 'INSTANT' }, { expires: '2027-03-01 00:01:00' }, { evidenceRef: '/tmp' }])
    assert.equal(typeof verify(change), 'string');
});

test('A19: decisions isolated by side, status, expiry, read projection and target version', () => {
  const source = { ...row, sourceApplicationId: 77, targetOpeningId: undefined, existing: undefined };
  assert.ok(inScope(access, 'SOURCE', source));
  assert.ok(!inScope(access, 'SOURCE', { ...source, targetApplicationId: 99 }));
  assert.ok(!inScope(access, 'TARGET', { ...row, sourceApplicationId: 77 }));
  assert.ok(!inScope(access, 'TARGET', { ...row, targetOpeningId: 888 }));
  assert.deepEqual(options(access, 'SOURCE', source), ['REVOKE']);
  assert.deepEqual(options(access, 'TARGET', { ...row, expiresAt: new Date(now).toISOString() }, now), ['EXPIRE']);
  assert.deepEqual(options(access, 'TARGET', { ...row, status: 'ACCEPTED' }), []);
  const accepted = verify({ decision: 'ACCEPT_EXISTING', targetApplicationId: 99 });
  assert.equal(accepted.targetVersion, 14);
  assert.equal(accepted.expectedVersion, 3);
  assert.ok(!('material' in accepted) && !('intentScope' in accepted));
  for (const change of [{ decision: 'ACCEPT_EXISTING', targetApplicationId: 88 }, { decision: 'EXPIRE' }, { decision: 'REVOKE' }])
    assert.equal(typeof verify(change), 'string');
  assert.equal(typeof verify({ decision: 'ACCEPT_EXISTING', targetApplicationId: 99 }, { ...row, status: 'PENDING' }), 'string');
});

test('A20: independent target material requires explicit confirmation on existing matches; no inherited files, notes or salary', () => {
  const fields = { name: '测试', phone: '13500000000', email: '', resumeText: '## 新正文', sourceCode: 'UNKNOWN',
    bodyFormat: 'MARKDOWN', salary: 'private', evaluation: 'private', sourceAssetId: 'old' };
  const material = materialBody(fields, true);
  assert.deepEqual(material, { name: '测试', phone: '13500000000', resumeText: '## 新正文', sourceCode: 'UNKNOWN', bodyFormat: 'MARKDOWN' });
  const accept = { decision: 'ACCEPT_NEW', independent: true };
  assert.equal(verify(accept, row, access, material).independent, true);
  assert.equal(typeof verify({ decision: 'ACCEPT_NEW' }, row, access, material), 'string');
  assert.equal(typeof verify(accept, row, { ...access, register: false }, material), 'string');
  const pdf = materialBody({ ...fields, resumeText: '', assetId: 'target-only' }, true);
  assert.equal(verify(accept, row, access, pdf).material.assetId, 'target-only');
  assert.equal(typeof verify(accept, row, { ...access, contact: false }, pdf), 'string');
  assert.equal(typeof materialBody({ ...fields, resumeText: '' }, true), 'string');
});
