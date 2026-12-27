import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { effectScope, reactive, ref } from 'vue';

const stubs = {
  '/@/store/auth/user-store': 'export const useUserStore = () => globalThis.permissionTest.user;',
  '/@/utils/error-reporting-utils': 'export const errorReporter = { captureError: (e) => globalThis.permissionTest.errors.push(e) };',
  '/@/api/http-client': `
    export const getRequest = (path) => globalThis.permissionTest.calls.push({ path });
    export const postRequest = (path, data) => globalThis.permissionTest.calls.push({ path, data });
  `,
};
registerHooks({
  resolve(name, context, next) {
    if (Object.hasOwn(stubs, name)) return { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stubs[name]) };
    return next(name, context);
  },
});
const { useAuthorizedQuery } = await import('../src/composables/use-authorized-query.ts');
const { roleApi } = await import('../src/api/permission/role-api.ts');
const flush = () => new Promise((resolve) => setImmediate(resolve));

test.beforeEach(() => {
  globalThis.permissionTest = {
    user: reactive({ token: 'first', isCurrentSession(expected) { return expected === undefined || expected === this.token; } }),
    errors: [],
    calls: [],
  };
});

function fixture(t, onDenied) {
  const role = ref(1);
  const allowed = ref(false);
  const pending = [];
  const scope = effectScope();
  t.after(() => scope.stop());
  const query = scope.run(() => useAuthorizedQuery(
    () => allowed.value ? role.value : null,
    (id) => new Promise((resolve, reject) => pending.push({ id, resolve, reject })),
    onDenied,
  ));
  return { role, allowed, pending, scope, query };
}

test('no read without permission, revocation clears data and invalidates earlier actions', async (t) => {
  const { allowed, pending, query } = fixture(t);
  await query.refresh();
  assert.equal(pending.length, 0);
  allowed.value = true;
  assert.equal(query.ready.value, false);
  pending[0].resolve([7]);
  await flush();
  const valid = query.capture();
  assert.equal(valid(), true);
  assert.equal(query.ready.value, true);
  allowed.value = false;
  assert.equal(query.ready.value, false);
  assert.equal(query.data.value, undefined);
  assert.equal(valid(), false);
  allowed.value = true;
  assert.equal(valid(), false);
  allowed.value = false;
  pending[1].resolve([99]);
  await flush();
  assert.equal(query.data.value, undefined);
});

test('switching roles and refreshing the same role discard stale results and selections', async (t) => {
  const { role, allowed, pending, query } = fixture(t);
  allowed.value = true;
  role.value = 2;
  role.value = 1;
  const refreshed = query.refresh();
  assert.deepEqual(pending.map(({ id }) => id), [1, 2, 1, 1]);
  pending[3].resolve([13]);
  await refreshed;
  pending[2].resolve([12]);
  pending[1].reject(new Error('old role'));
  pending[0].resolve([11]);
  await flush();
  assert.deepEqual(query.data.value, [13]);
  assert.deepEqual(globalThis.permissionTest.errors, []);
  const failed = query.refresh();
  assert.equal(query.data.value, undefined);
  pending[4].reject(new Error('denied'));
  await failed;
  assert.equal(globalThis.permissionTest.errors.length, 1);
  assert.equal(query.ready.value, false);
  assert.equal(query.loading.value, false);
});

test('session changes and unmount discard pending data', async (t) => {
  const { allowed, pending, query, scope } = fixture(t);
  allowed.value = true;
  globalThis.permissionTest.user.token = 'second';
  pending[0].resolve(['old']);
  await flush();
  assert.equal(query.data.value, undefined);
  scope.stop();
  pending[1].resolve(['disposed']);
  await flush();
  await query.refresh();
  assert.equal(query.data.value, undefined);
  assert.equal(pending.length, 2);
});

test('role API separates regular members, residual IDs and ID-only preselection', () => {
  const params = { roleId: 5, pageNum: 1, pageSize: 10 };
  roleApi.getEmployeePage({ ...params, residual: false });
  roleApi.getEmployeePage({ ...params, residual: true });
  roleApi.getSelectedIds(5);
  assert.deepEqual(globalThis.permissionTest.calls, [
    { path: '/role/employee/queryEmployee', data: { ...params, residual: false } },
    { path: '/role/employee/queryEmployee', data: { ...params, residual: true } },
    { path: '/role/employee/selectedIds/5' },
  ]);
});

test('detail failures allow retry while a current denial clears the enclosing scope', async (t) => {
  let denied = 0;
  const { role, allowed, pending, query } = fixture(t, () => { denied++; });
  allowed.value = true;
  pending[0].reject(new Error('offline'));
  await flush();
  assert.equal(denied, 0);
  assert.equal(query.loading.value, false);
  const retry = query.refresh();
  pending[1].resolve(['allowed']);
  await retry;
  assert.equal(query.ready.value, true);
  role.value = 2;
  pending[2].reject({ data: { code: 30005 } });
  await flush();
  assert.equal(query.data.value, undefined);
  assert.equal(denied, 1);
  const again = query.refresh();
  pending[3].reject({ response: { status: 403 } });
  await again;
  assert.equal(denied, 2);
});

test('A to B to A and account changes ignore late denials as well as late data', async (t) => {
  let denied = 0;
  const { role, allowed, pending, query } = fixture(t, () => { denied++; });
  allowed.value = true;
  role.value = 2;
  role.value = 1;
  globalThis.permissionTest.user.token = 'new';
  pending[3].resolve(['current']);
  await flush();
  pending[0].resolve(['old']);
  pending[1].reject({ data: { code: 30005 } });
  pending[2].reject({ response: { status: 403 } });
  await flush();
  assert.equal(denied, 0);
  assert.deepEqual(query.data.value, ['current']);
  assert.deepEqual(globalThis.permissionTest.errors, []);
});
