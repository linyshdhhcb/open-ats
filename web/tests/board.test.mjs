import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { advanceBody, boardGrants, canAdvance, ownerBoard, sharedBoard } from '../src/views/application/board-policy.ts';
import { stageLabels, displayDuration } from '../src/utils/application-stage-utils.ts';

const grant = {
  employeeId: 11, companyId: 4, assignmentId: 32, roleCode: 'R04', departmentId: 5, status: 'ACTIVE',
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_ADVANCE', 'RESUME_READ'], fields: ['CONTACT'],
};
const opening = { openingId: 20, ownerEmployeeId: 11, ownerAssignmentId: 32, departmentId: 5, companyId: 4 };
const row = { openingId: 20, applicationId: 52, stage: 'SCREENING', version: 4, canAdvance: true,
  visitId: 82, flowVersion: 1, targets: [{ targetStage: 'INTERVIEW', label: '面试', reasonRequired: false, reasons: [] }] };
const company = (...assignments) => ({ companyId: 4, departmentIds: [5, 6], assignments });
const access = ownerBoard(company(grant), 11, opening, true, true);
const readonly = { openingId: 20, detail: false, contact: false, advance: false };

test('board access requires current owner assignment and both read actions on that grant', () => {
  assert.deepEqual(access, { openingId: 20, detail: true, contact: true, advance: true });
  assert.deepEqual(ownerBoard(company(grant), 11, opening, false, false), readonly);
  const minimal = { ...grant, actions: ['OPENING_READ', 'APPLICATION_READ'] };
  assert.deepEqual(ownerBoard(company(minimal, { ...grant, assignmentId: 35 }), 11, opening, true, true), readonly);
  for (const change of [
    { companyId: 9 }, { employeeId: 9 }, { roleCode: 'R03' }, { departmentId: 6 }, { assignmentId: 35 },
    { status: 'EXPIRED' }, { status: 'REVOKED' }, { actions: ['OPENING_READ'] }, { actions: ['APPLICATION_READ'] },
  ]) assert.equal(ownerBoard(company({ ...grant, ...change }), 11, opening, true, true), undefined);
});

test('shared board never exposes contact or transitions even with full grants and a positive server flag', () => {
  const grants = boardGrants(company(grant), 11);
  assert.equal(sharedBoard(20, [], true), undefined);
  assert.equal(sharedBoard(-1, grants, true), undefined);
  assert.deepEqual(sharedBoard(20, grants, false), readonly);
  assert.deepEqual(sharedBoard(20, grants, true), { ...readonly, detail: true });
  assert.equal(canAdvance(sharedBoard(20, grants, true), row), false);
});

test('advance command uses server targets, visit, flow revision and captured version', () => {
  const base = { applicationId: 52, targetStage: 'INTERVIEW', expectedVersion: 4, requestId: 'req', flowVersion: 1, visitId: 82 };
  assert.deepEqual(advanceBody(access, row, ' ', 'req'), base);
  assert.deepEqual(advanceBody(access, row, ' 初筛通过 ', 'req'), { ...base, reason: '初筛通过' });
  assert.equal(advanceBody(access, row, 'x'.repeat(201), 'req'), undefined);
  for (const change of [{ stage: 'INTERVIEW' }, { stage: 'WAIT_RESPONSE' }, { openingId: 22 }, { canAdvance: false },
      { flowVersion: undefined, visitId: undefined, targets: undefined }, { visitId: null }, { version: undefined },
      { version: 0 }, { applicationId: -1 }, { flowVersion: undefined }, { targets: undefined }]) {
    assert.equal(advanceBody(access, { ...row, ...change }, '', 'req'), undefined);
  }
});

test('waiving a missing review binds each reason to the participant version and never opens direct advance', () => {
  const card = { ...row, stage: 'INTERVIEW', visitId: 16, flowVersion: 2, canAdvance: false, targets: [],
    waiverTargets: [{ targetStage: 'FINAL', reasons: [], reasonRequired: false }],
    missingReviews: [{ participationId: 27, version: 6, roundNo: 1, reviewerName: 'A' },
      { participationId: 28, version: 3, roundNo: 2, reviewerName: 'B' }] };
  const command = (role, reasons) => advanceBody(role, card, '', 'req', 'FINAL', undefined, reasons);
  assert.equal(canAdvance(access, card), true);
  assert.equal(canAdvance(readonly, card), false);
  assert.equal(command(access), undefined);
  assert.equal(command(access, { 27: '缺席' }), undefined);
  assert.equal(command(readonly, { 27: '缺席', 28: '已调岗' }), undefined);
  assert.deepEqual(command(access, { 27: ' 缺席 ', 28: '已调岗' }).reviewWaivers,
    [{ participationId: 27, version: 6, reason: '缺席' }, { participationId: 28, version: 3, reason: '已调岗' }]);
});

test('detail stage and duration labels cover closed and newly opened visits', () => {
  assert.equal(stageLabels.WAIT_RESPONSE, '待回应');
  assert.equal(stageLabels.INTERVIEW, '面试');
  assert.equal(stageLabels.SCREENING, '初筛');
  assert.equal(displayDuration(0), '0秒');
  assert.equal(displayDuration(90065), '1天1小时1分5秒');
});

test('board uses separate stage queries and the agreed advance endpoint', async t => {
  const stub = 'export const getRequest = url => [url]; export const postRequest = (url, data) => [url, data];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { applicationApi } = await import('../src/api/application/application-api.ts');
  const visit = { applicationId: 52, expectedVersion: 4, visitId: 82, flowVersion: 2 };
  const preview = { ...visit, action: 'RETURN' };
  const back = { ...visit, targetStage: 'SCREENING', reasonCode: 'CHECK', requestId: 'return' };
  assert.deepEqual(applicationApi.actionPreview(preview), ['/application/actionPreview', preview]);
  const eliminate = { ...visit, reasonCode: 'CHECK', requestId: 'eliminate' };
  const proof = { evidenceRef: 'E1', verifiedAt: '2024-01-02T03:00:00.000Z' };
  const reactivate = { ...visit, targetStage: 'SCREENING', ...proof, requestId: 'reactivate' };
  const withdraw = { ...visit, reasonCode: 'WITHDRAW', ...proof, requestId: 'withdraw' };
  assert.deepEqual(applicationApi.withdraw(withdraw), ['/application/withdraw', withdraw]);
  assert.deepEqual(applicationApi.eliminate(eliminate), ['/application/eliminate', eliminate]);
  assert.deepEqual(applicationApi.reactivate(reactivate), ['/application/reactivate', reactivate]);
  assert.deepEqual(applicationApi.returnStage(back), ['/application/returnStage', back]);
  assert.deepEqual(applicationApi.boardFlows({ openingId: 20 }), ['/application/boardFlows', { openingId: 20 }]);
  for (const filter of [{ capability: 'SCHEDULE' }, { capability: 'DRAFT' }, { flowVersion: 2, stage: 'REVIEW' }]) {
    const data = { openingId: 20, pageNum: 1, pageSize: 10, ...filter };
    assert.deepEqual(applicationApi.queryPage(data), ['/application/queryPage', data]);
  }
  for (const stage of ['SCREENING', 'INTERVIEW', 'WAIT_RESPONSE']) {
    const body = { openingId: 20, stage, flowVersion: 1, pageNum: stage === 'SCREENING' ? 2 : 1, pageSize: 8 };
    assert.deepEqual(applicationApi.queryPage(body), ['/application/queryPage', body]);
  }
  const input = advanceBody(access, row, '', 'req');
  assert.deepEqual(applicationApi.advance(input), ['/application/advance', input]);
});
