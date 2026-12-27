import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { positiveId, requestId, departmentIds } from '../src/utils/recruiting-id-utils.ts';
import { canManage, canRevoke } from '../src/views/recruiting/assignment-policy.ts';

const admin = {
  companyId: 7, employeeId: 11, roleCode: 'R02', status: 'ACTIVE',
  departmentId: null, actions: ['MANAGE_ASSIGNMENTS'],
};
const company = { companyId: 7, assignments: [admin] };
const hr = { ...admin, employeeId: 14, roleCode: 'R04', actions: ['OPENING_READ'] };

test('assignment management requires an active personal company-wide grant in the selected company', () => {
  assert.equal(canManage(company, 11), true);
  assert.equal(canManage(company, 12), false);
  assert.equal(canManage(undefined, 11), false);
  for (const change of [
    { companyId: 8 }, { roleCode: 'R04' }, { departmentId: 2 }, { actions: [] },
    { status: 'EXPIRED' }, { status: 'REVOKED' }, { status: 'INACTIVE' },
  ]) {
    assert.equal(canManage({ companyId: 7, assignments: [{ ...admin, ...change }] }, 11), false);
  }
});

test('managers revoke only other active HR or manager assignments in the selected scope', () => {
  assert.equal(canRevoke(hr, company, 11), true);
  assert.equal(canRevoke({ ...hr, roleCode: 'R03' }, company, 11), true);
  assert.equal(canRevoke(hr, company, 12), false);
  for (const change of [
    { companyId: 8 }, { employeeId: 11 }, { roleCode: 'R02' }, { status: 'REVOKED' }, { status: 'EXPIRED' },
  ]) {
    assert.equal(canRevoke({ ...hr, ...change }, company, 11), false);
  }
});

test('manual staff and department IDs reject unsafe numeric conversion and partial lists', () => {
  assert.equal(positiveId(' 12 '), 12);
  for (const value of ['', '0', '1e2', '-2', '3.2', '9007199254740993', '15a']) assert.equal(positiveId(value), undefined);
  assert.deepEqual(departmentIds('10，12、13 12'), [10, 12, 13]);
  assert.deepEqual(departmentIds('10, invalid'), []);
  assert.deepEqual(departmentIds(''), []);
  assert.match(requestId(), /^[0-9a-f]{32}$/);
  assert.notEqual(requestId(), requestId());
});

test('T02-R1 uses only the staff context and four explicit recruiting POST routes', async (t) => {
  const stub = 'export const getRequest = url => ["GET", url]; export const postRequest = (url, data) => ["POST", url, data];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { assignmentApi } = await import('../src/api/recruiting/assignment-api.ts');
  assert.deepEqual(assignmentApi.context(), ['GET', '/recruiting/context']);
  const inputs = {
    assignments: { companyId: 7, pageNum: 1, pageSize: 10 },
    initialize: { requestId: requestId(), approvalRef: 'TEST', companyName: '示例', departmentIds: [1], adminEmployeeId: 11 },
    grant: { requestId: requestId(), approvalRef: 'TEST', companyId: 7, employeeId: 14, departmentId: null, actions: ['APPLICATION_READ'], fields: [], validUntil: null },
    revoke: { requestId: requestId(), companyId: 7, assignmentId: 12, expectedVersion: 1, reason: '测试' },
  };
  for (const [action, input] of Object.entries(inputs)) {
    assert.deepEqual(assignmentApi[action](input), ['POST', '/recruiting/' + action, input]);
  }
});
