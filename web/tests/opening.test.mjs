import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { allowedDepartments, canReassign, withinReadScope } from '../src/views/opening/opening-policy.ts';

const grant = {
  companyId: 2, assignmentId: 30, employeeId: 22, departmentId: 8, roleCode: 'R03', status: 'ACTIVE',
  actions: ['OPENING_READ', 'OPENING_CREATE', 'OPENING_REASSIGN'],
};
const opening = { openingId: 12, companyId: 2, departmentId: 8, ownerEmployeeId: 44, ownerAssignmentId: 30 };
const company = (...assignments) => ({ companyId: 2, departmentIds: [8, 9], assignments });

test('opening actions require the selected company, current employee, valid role and department', () => {
  assert.deepEqual(allowedDepartments(company(grant), 22, 'OPENING_CREATE'), [8]);
  assert.deepEqual(allowedDepartments(company({ ...grant, departmentId: null }), 22, 'OPENING_CREATE'), [8, 9]);
  for (const change of [
    { companyId: 3 }, { employeeId: 44 }, { roleCode: 'R02' }, { status: 'EXPIRED' },
    { status: 'REVOKED' }, { actions: ['OPENING_READ'] }, { departmentId: 5 },
  ]) assert.deepEqual(allowedDepartments(company({ ...grant, ...change }), 22, 'OPENING_CREATE'), []);
});

test('HR sees owned openings only, manager sees the authorized department, creation alone grants no reads', () => {
  const hr = company({ ...grant, roleCode: 'R04' });
  assert.equal(withinReadScope(hr, 22, opening), false);
  assert.equal(withinReadScope(hr, 22, { ...opening, ownerEmployeeId: 22 }), true);
  assert.equal(withinReadScope(hr, 22, { ...opening, ownerEmployeeId: 22, ownerAssignmentId: 31 }), false);
  assert.equal(withinReadScope(company(grant), 22, opening), true);
  assert.equal(withinReadScope(company(grant), 22, { ...opening, departmentId: 9 }), false);
  assert.equal(withinReadScope(company({ ...grant, actions: ['OPENING_CREATE'] }), 22, opening), false);
});

test('reassign requires both actions on the same manager grant', () => {
  assert.equal(canReassign(company(grant), 22, opening), true);
  assert.equal(canReassign(company(grant), 22, { ...opening, companyId: 4 }), false);
  assert.equal(canReassign(company({ ...grant, roleCode: 'R04' }), 22, opening), false);
  assert.equal(canReassign(company({ ...grant, status: 'REVOKED' }), 22, opening), false);
  assert.equal(canReassign(company({ ...grant, actions: ['OPENING_READ'] }, { ...grant, actions: ['OPENING_REASSIGN'] }), 22, opening), false);
});

test('T03-R1 uses the agreed paths and preserves original target date, grant ID and version', async (t) => {
  const stub = 'export const getRequest = url => ["GET", url]; export const postRequest = (url, data) => ["POST", url, data];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { openingApi } = await import('../src/api/opening/opening-api.ts');
  assert.deepEqual(openingApi.detail(12), ['GET', '/opening/detail/12']);
  const { flowApi } = await import('../src/api/application/flow-api.ts');
  for (const name of ['queryPage', 'detail', 'save', 'publish', 'retire']) {
    const data = { companyId: 2, flowRevisionId: 5, expectedVersion: 3, requestId: name };
    assert.deepEqual(flowApi[name](data), ['POST', '/application/flow/' + name, data]);
  }
  const inputs = {
    queryPage: { companyId: 2, pageNum: 1, pageSize: 10, keyword: '开发' },
    create: { companyId: 2, departmentId: 8, title: '开发', location: '上海', ownerEmployeeId: 44, seatCount: 2, targetDate: '2030-01-01', requestId: 'first' },
    bindFlow: { openingId: 12, expectedVersion: 4, flowRevisionId: 8, requestId: 'bind' },
    templatePage: { companyId: 2, openingId: 12, pageNum: 1, pageSize: 10 },
    saveTemplate: { companyId: 2, scope: 'COMPANY', expectedVersion: 0, requestId: 'template' },
    reviseJD: { openingId: 12, expectedVersion: 3, templateId: 1, templateRevisionNo: 2, requestId: 'jd' },
    changePreview: { openingId: 12, expectedVersion: 3, confidential: true },
    setConfidentiality: { openingId: 12, expectedVersion: 3, confidential: true, reason: '保密', requestId: 'private' },
    stopIntake: { openingId: 12, expectedVersion: 4, reason: '在途', requestId: 'stop' },
    resumeIntake: { openingId: 12, expectedVersion: 5, reason: '重启', requestId: 'resume' },
    reassign: { openingId: 12, ownerEmployeeId: 13, previousAssignmentId: 30, expectedVersion: 4, reason: '调岗', requestId: 'second' },
  };
  for (const [name, data] of Object.entries(inputs)) {
    assert.deepEqual(openingApi[name](data), ['POST', '/opening/' + name, data]);
  }
});
