import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { createPinia, setActivePinia } from 'pinia';
import axios from 'axios';
import keys from '../src/constants/storage-key-constants.ts';

// Use the real store, login API and Axios interceptors, with one shared browser storage.
const saved = new Map();
globalThis.localStorage = {
  getItem: (key) => saved.get(key) ?? null,
  setItem: (key, value) => saved.set(key, value),
  removeItem: (key) => saved.delete(key),
};
const stubs = {
  '/@/utils/encryption-utils': 'export const decryptData = null, encryptData = null;',
  'ant-design-vue': 'export const Modal = {}, message = {};',
};
registerHooks({
  resolve(name, context, next) {
    if (Object.hasOwn(stubs, name)) return { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stubs[name]) };
    if (name.startsWith('/@/')) return { shortCircuit: true, url: new URL('../src/' + name.slice(3) + '.ts', import.meta.url).href };
    return next(name, context);
  },
  load(url, context, next) {
    const result = next(url, context);
    if (url.endsWith('/http-client.ts') || url.endsWith('/error-reporting-utils.ts')) {
      result.source = result.source.toString().replaceAll('import.meta.env', '({})');
    }
    return result;
  },
});
const requests = [];
axios.defaults.adapter = async (config) => {
  requests.push(config.url);
  return { data: { code: 0, data: 0 }, config, status: 200, headers: { 'content-type': 'application/json' } };
};
const { store } = await import('../src/store/index.ts');
const { useUserStore } = await import('../src/store/auth/user-store.ts');
const { loginApi } = await import('../src/api/auth/login-api.ts');
const { hasWebPermission } = await import('../src/directives/permission-directive.ts');

const profile = (id) => ({ employeeId: id, token: 'fixture-' + id, menuList: [], administratorFlag: false });
const flush = () => new Promise((resolve) => setImmediate(resolve));

test.beforeEach(() => {
  saved.clear();
  useUserStore(store).$reset();
  requests.length = 0;
});

test('another window replaces the login while the old window is on an employee page', async () => {
  const old = useUserStore(store);
  assert.equal(old.startSession(profile(1)), true);
  await flush();
  assert.deepEqual(requests, ['/support/message/getUnreadCount']);
  localStorage.setItem(keys.USER_TOKEN, profile(2).token);
  localStorage.setItem(keys.USER_TAG_NAV, '[]');
  const tab = useUserStore(createPinia());
  requests.length = 0;

  assert.equal(old.isCurrentSession(), false);
  assert.equal(old.logout(profile(1).token), false);
  assert.equal(old.setUserLoginInfo(profile(1)), false);
  assert.equal(old.setUserLoginInfo(profile(2)), false);
  assert.equal(old.startSession(profile(3)), false);
  assert.equal(old.employeeId, 1);
  await assert.rejects(loginApi.logout(), axios.isCancel);
  assert.deepEqual(requests, []);
  assert.equal(localStorage.getItem(keys.USER_TOKEN), profile(2).token);
  assert.equal(localStorage.getItem(keys.USER_TAG_NAV), '[]');
  assert.equal(tab.isCurrentSession(), true);
  assert.equal(tab.logout(profile(2).token), true);
  assert.equal(saved.size, 0);
});

test('old logout completion cannot clear a new login in the same window', async () => {
  const user = useUserStore(store);
  assert.ok(user.startSession(profile(1)));
  const original = user.token;
  assert.ok(user.logout(original));
  assert.ok(user.startSession(profile(2)));
  assert.equal(user.logout(original), false);
  assert.equal(user.setUserLoginInfo(profile(1)), false);
  assert.equal(user.employeeId, 2);
  assert.equal(localStorage.getItem(keys.USER_TOKEN), profile(2).token);
  await flush();
  assert.ok(user.logout(user.token));
});

test('T06 late unread counts cannot override newer counts or a replacement login', async (t) => {
  const { messageApi } = await import('../src/api/notification/message-api.ts');
  const pending = [];
  t.mock.method(messageApi, 'getUnreadCount', () => new Promise(resolve => pending.push(resolve)));
  const user = useUserStore(store);
  assert.ok(user.startSession(profile(1)));
  const newest = user.queryUnreadMessageCount();
  pending[1]({ data: 3 });
  await newest;
  pending[0]({ data: 42 });
  await flush();
  assert.equal(user.unreadMessageCount, 3);
  const old = user.queryUnreadMessageCount();
  assert.ok(user.logout(user.token));
  assert.ok(user.startSession(profile(2)));
  pending[3]({ data: 1 });
  await flush();
  pending[2]({ data: 55 });
  await old;
  assert.equal(user.unreadMessageCount, 1);
});

test('dictionary reads and the two toggle actions are independent for ordinary employees', () => {
  const pinia = createPinia();
  setActivePinia(pinia);
  const user = useUserStore(pinia);
  const codes = ['support:dict:query', 'support:dictData:query', 'support:dict:updateDisabled', 'support:dictData:updateDisabled'];
  for (const grant of codes) {
    user.pointsList = [{ webPerms: grant }];
    for (const action of codes) assert.equal(hasWebPermission(action), grant === action);
  }
  user.pointsList = [];
  for (const action of codes) assert.equal(hasWebPermission(action), false);
  user.administratorFlag = true;
  for (const action of codes) assert.equal(hasWebPermission(action), true);
});
