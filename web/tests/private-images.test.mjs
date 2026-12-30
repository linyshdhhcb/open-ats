// Run offline with Node 24: node --test tests/private-images.test.mjs
import assert from 'node:assert/strict';
import { resolveObjectURL } from 'node:buffer';
import { readFileSync } from 'node:fs';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { effectScope, nextTick, reactive, ref } from 'vue';
import axios from 'axios';

const source = (name) => new URL('../src/' + name, import.meta.url);
test('image views never bind server-supplied URLs', () => {
  for (const path of [
    'components/file/file-upload.vue',
    'components/file/file-preview-modal.vue',
    'views/auth/account/components/account-profile.vue',
    'layout/components/header-user-space/header-avatar.vue',
  ]) {
    assert.doesNotMatch(readFileSync(source(path), 'utf8').split('<style')[0], /\.(fileUrl|avatar)\b/, path);
  }
});

// Keep Vue, the API and the actual Axios interceptors. Replace the browser and the network.
let token = 'synthetic';
const logouts = [];
const messages = [];
const modals = [];
const user = reactive({
  get token() { return token; },
  isCurrentSession() { return true; },
  employeeId: 1,
  avatar: 'https://ignored.invalid/avatar',
  avatarVersion: 0,
  logout() {
    logouts.push(token);
    token = '';
    return true;
  },
});
globalThis.testUser = user;
globalThis.testMessages = messages;
globalThis.testModals = modals;
globalThis.window = new EventTarget();
globalThis.location = { href: '/home' };
globalThis.localStorage = { getItem: () => token };
const requests = [];
let respond;
let responseHeaders;
axios.defaults.adapter = async (config) => {
  requests.push(config);
  const data = await respond();
  const headers = { 'content-type': data instanceof Blob ? data.type : 'application/json', ...responseHeaders };
  return { data, config, status: 200, headers };
};
const stubs = {
  '/@/store/auth/user-store': 'export const useUserStore = () => globalThis.testUser;',
  '/@/utils/encryption-utils': 'export const decryptData = null, encryptData = null;',
  'ant-design-vue': `
    export const Modal = { error(options) { globalThis.testModals.push(options); } };
    export const message = { error(text) { globalThis.testMessages.push(text); }, destroy() {} };
  `,
};
registerHooks({
  resolve(name, context, next) {
    if (Object.hasOwn(stubs, name)) return { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stubs[name]) };
    if (name.startsWith('/@/')) return { shortCircuit: true, url: source(name.slice(3) + '.ts').href };
    return next(name, context);
  },
  load(url, context, next) {
    const result = next(url, context);
    if (url.endsWith('/http-client.ts')) result.source = result.source.toString().replaceAll('import.meta.env', '({})');
    return result;
  },
});
const flush = () => new Promise((resolve) => setImmediate(resolve));
const image = (type = 'image/png') => new Blob(['fixture'], { type });

test('fixed authenticated endpoints, raster types only, logout and replacement revoke previous URLs', async () => {
  const { useAvatar, useFilePreview } = await import('../src/composables/use-private-image.ts');
  const scope = effectScope();
  respond = () => image();
  const avatar = scope.run(useAvatar);
  const preview = scope.run(useFilePreview);
  await flush();
  assert.equal(requests[0].url, '/support/file/avatar');
  assert.equal(requests[0].params, undefined);
  const first = avatar.value;
  assert.match(first, /^blob:/);
  user.avatarVersion++;
  await flush();
  assert.notEqual(avatar.value, first);
  assert.equal(resolveObjectURL(first), undefined);
  for (const key of ['private/a.png', 'private/a?b=c&x=1', 'https://ignored.invalid']) {
    preview.showPreview({ fileKey: key, fileType: 'png' });
    await flush();
    assert.match(preview.previewUrl.value, /^blob:/);
    const req = requests.at(-1);
    assert.equal(req.url, '/support/file/downLoad');
    assert.deepEqual(req.params, { fileKey: key });
    const previous = preview.previewUrl.value;
    preview.closePreview();
    await nextTick();
    assert.equal(resolveObjectURL(previous), undefined);
  }
  for (const mime of ['application/json', 'image/svg+xml', 'text/html', 'application/octet-stream', '']) {
    respond = () => image(mime);
    preview.showPreview({ fileKey: 'private/denied.png', fileType: 'png' });
    await flush();
    assert.ok(!preview.previewUrl.value);
  }
  let complete;
  respond = () => new Promise((resolve) => (complete = resolve));
  preview.showPreview({ fileKey: 'private/late.png', fileType: 'png' });
  await flush();
  const beforeLogout = avatar.value;
  user.employeeId = 0;
  complete(image());
  await flush();
  assert.equal(resolveObjectURL(beforeLogout), undefined);
  assert.ok(!avatar.value && !preview.previewUrl.value);
  for (const req of requests) {
    assert.equal(req.baseURL, '/api');
    assert.equal(req.headers.Authorization, 'Bearer synthetic');
    assert.equal(req.responseType, 'blob');
  }
  scope.stop();
});

test('thumbnails handle changes, storage events and unmount without retaining old URLs', async () => {
  const { useFileThumbnails } = await import('../src/composables/use-private-image.ts');
  const scope = effectScope();
  user.employeeId = 2;
  const files = ref([{ fileKey: 'first', fileType: 'png' }, { fileKey: 'notes', fileType: 'txt' }]);
  const count = requests.length;
  let complete;
  respond = () => new Promise((resolve) => (complete = resolve));
  const thumbs = scope.run(() => useFileThumbnails(() => files.value));
  await flush();
  assert.equal(requests.length, count + 1);
  respond = () => image('image/jpeg;charset=utf-8');
  files.value = [{ fileKey: 'next', fileType: 'JPG' }];
  await flush();
  const next = thumbs.value.get('next');
  assert.ok(resolveObjectURL(next));
  complete(image());
  await flush();
  assert.deepEqual([...thumbs.value], [['next', next]]);
  assert.ok(requests[count].signal.aborted);
  window.dispatchEvent(Object.assign(new Event('storage'), { key: 'openats_user_token' }));
  assert.equal(resolveObjectURL(next), undefined);
  files.value = [{ fileKey: 'last', fileType: 'gif' }];
  await flush();
  const last = thumbs.value.get('last');
  assert.ok(resolveObjectURL(last));
  scope.stop();
  assert.equal(resolveObjectURL(last), undefined);
});

function startSession(t) {
  token = 'first';
  location.href = '/home';
  logouts.length = messages.length = modals.length = 0;
  t.mock.timers.enable({ apis: ['setTimeout'] });
}

function errorBody(code, binary) {
  const body = { code, msg: 'fixture ' + code };
  return binary ? new Blob([JSON.stringify(body)], { type: 'application/json;charset=UTF-8' }) : body;
}

async function expectRejection(body) {
  const { getRequest, getImageBlob } = await import('../src/api/http-client.ts');
  if (body instanceof Blob) {
    await assert.rejects(getImageBlob('/support/file/avatar', new AbortController().signal), (error) => error === body);
  } else {
    await assert.rejects(getRequest('/login/getLoginInfo'), (error) => error.data === body);
  }
}

test('staff JSON succeeds only for numeric code 0 and never accepts code 1 or missing codes', async (t) => {
  startSession(t);
  const { getRequest } = await import('../src/api/http-client.ts');
  const accepted = { code: 0, msg: 'ok', data: { id: 7 } };
  respond = () => accepted;
  assert.equal(await getRequest('/login/getLoginInfo'), accepted);
  for (const code of [1, undefined, null, '0']) {
    const body = { code, msg: 'unexpected response', data: { id: 8 } };
    respond = () => body;
    await expectRejection(body);
  }
  assert.deepEqual(messages, Array(4).fill('unexpected response'));
  assert.deepEqual(logouts, []);
});

for (const binary of [false, true]) {
  const kind = binary ? 'Blob' : 'JSON';
  for (const [code, delay] of [[10001, 0], [30005, 0], [30007, 300], [30008, 300], [30012, 3000]]) {
    test(`${kind} error ${code} preserves the rejection and only expires invalid sessions`, async (t) => {
      startSession(t);
      const body = errorBody(code, binary);
      respond = () => body;
      await expectRejection(body);
      const expectedMessage = delay === 300 ? '您没有登录，请重新登录' : !delay && !binary ? 'fixture ' + code : undefined;
      assert.deepEqual(messages, expectedMessage ? [expectedMessage] : []);
      if (delay) t.mock.timers.tick(delay - 1);
      assert.deepEqual(logouts, []);
      assert.equal(modals.length, code === 30012 ? 1 : 0);
      if (code === 30012) assert.equal(modals[0].content, 'fixture 30012');
      t.mock.timers.tick(delay ? 1 : 3000);
      assert.deepEqual(logouts, delay ? ['first'] : []);
      assert.equal(location.href, delay ? '/' : '/home');
    });
  }

  test(`${kind} response from an old session cannot expire a replacement`, async (t) => {
    startSession(t);
    for (const code of [30007, 30008, 30012]) {
      const body = errorBody(code, binary);
      let complete;
      respond = () => new Promise((resolve) => (complete = resolve));
      const pending = expectRejection(body);
      await flush();
      assert.equal(requests.at(-1).headers.Authorization, 'Bearer ' + token);
      token = 'replacement-' + code;
      complete(body);
      await pending;
    }
    assert.deepEqual(messages, []);
    assert.deepEqual(modals, []);
    t.mock.timers.tick(3000);
    assert.deepEqual(logouts, []);
    assert.equal(location.href, '/home');
  });

  test(`${kind} queued timers and an idle modal cannot expire a later login`, async (t) => {
    startSession(t);
    for (const code of [30007, 30008, 30012]) {
      const body = errorBody(code, binary);
      respond = () => body;
      await expectRejection(body);
    }
    token = 'replacement';
    modals[0].onOk();
    t.mock.timers.tick(3000);
    assert.deepEqual(logouts, []);
    assert.equal(location.href, '/home');
  });
}

test('downloads retain server errors and malformed JSON fallback without duplicate expiry messages', async (t) => {
  startSession(t);
  const { getDownload } = await import('../src/api/http-client.ts');
  for (const body of [errorBody(30005, true), errorBody(10001, true), image('application/json'), errorBody(30007, true)]) {
    respond = () => body;
    const read = t.mock.method(body, 'text');
    const pending = getDownload('/support/file/downLoad', { fileKey: 'fixture' });
    assert.ok(pending instanceof Promise);
    await pending;
    assert.equal(read.mock.callCount(), 1);
  }
  assert.deepEqual(messages, ['fixture 30005', 'fixture 10001', '下载失败', '您没有登录，请重新登录']);
  t.mock.timers.tick(300);
  assert.deepEqual(logouts, ['first']);
});

test('a download is created only for an allowed file and its URL is released after use', async (t) => {
  startSession(t);
  const { fileApi } = await import('../src/api/file/file-api.ts');
  const clicked = [];
  const attached = new Set();
  window.URL = URL;
  globalThis.document = {
    body: {
      appendChild(link) { attached.add(link); },
      removeChild(link) { attached.delete(link); },
    },
    createElement(tag) {
      assert.equal(tag, 'a');
      return {
        style: {},
        setAttribute(key, value) { this[key] = value; },
        click() {
          assert.ok(attached.has(this));
          clicked.push({ name: this.download, url: this.href, blob: resolveObjectURL(this.href) });
        },
      };
    },
  };
  t.after(() => {
    delete globalThis.document;
    delete window.URL;
    responseHeaders = undefined;
  });
  const key = 'private/fixture.pdf';
  responseHeaders = { 'content-disposition': 'attachment;filename=fixture%20file.pdf' };
  respond = () => image('application/pdf');
  await fileApi.download(key);
  assert.equal(requests.at(-1).headers.Authorization, 'Bearer first');
  assert.deepEqual(requests.at(-1).params, { fileKey: key });
  assert.equal(clicked.length, 1);
  assert.equal(clicked[0].name, 'fixture file.pdf');
  assert.equal(await clicked[0].blob.text(), 'fixture');
  assert.equal(resolveObjectURL(clicked[0].url), undefined);

  respond = () => errorBody(30005, true);
  await fileApi.download(key);
  assert.equal(clicked.length, 1);
  assert.equal(attached.size, 0);
  assert.deepEqual(messages, ['fixture 30005']);
  responseHeaders = { 'content-disposition': 'attachment;filename=fixture.json' };
  const json = errorBody(30007, true);
  respond = () => json;
  await fileApi.download('private/fixture.json');
  assert.equal(clicked.length, 2);
  assert.equal(clicked[1].name, 'fixture.json');
  assert.equal(await clicked[1].blob.text(), await json.text());
  assert.equal(resolveObjectURL(clicked[1].url), undefined);
  assert.deepEqual(messages, ['fixture 30005']);
  t.mock.timers.tick(3000);
  assert.deepEqual(logouts, []);
});

test('idle confirmation ends only the current session and login can succeed before its timer fires', async (t) => {
  startSession(t);
  const { loginApi } = await import('../src/api/auth/login-api.ts');
  const body = errorBody(30012, true);
  respond = () => body;
  await expectRejection(body);
  modals[0].onOk();
  assert.deepEqual(logouts, ['first']);
  const success = { code: 0, data: { token: 'replacement' } };
  respond = () => success;
  const result = await loginApi.login({});
  assert.equal(requests.at(-1).headers.Authorization, undefined);
  assert.equal(result, success);
  token = result.data.token;
  t.mock.timers.tick(3000);
  assert.deepEqual(logouts, ['first']);
  assert.equal(token, 'replacement');
  assert.equal(await loginApi.getLoginInfo(), success);
  assert.equal(requests.at(-1).headers.Authorization, 'Bearer replacement');
  respond = () => ({ code: 0 });
  await loginApi.logout();
  assert.equal(requests.at(-1).url, '/login/logout');
  assert.equal(requests.at(-1).headers.Authorization, 'Bearer replacement');
});

test('an old successful profile or file response is cancelled after another login', async (t) => {
  startSession(t);
  const { getRequest, getImageBlob } = await import('../src/api/http-client.ts');
  for (const binary of [false, true]) {
    let complete;
    respond = () => new Promise((resolve) => (complete = resolve));
    const pending = binary ? getImageBlob('/support/file/avatar', new AbortController().signal) : getRequest('/login/getLoginInfo');
    await flush();
    token += '-next';
    complete(binary ? image() : { code: 0, data: { employeeId: 1 } });
    await assert.rejects(pending, axios.isCancel);
  }
  assert.deepEqual(messages, []);
  assert.deepEqual(logouts, []);
});
