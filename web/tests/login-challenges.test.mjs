import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { effectScope } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';

const challengesUrl = new URL('../src/views/auth/login/login-challenges.ts', import.meta.url);
const stubs = {
  '/@/api/auth/login-api': `export const loginApi = {
    getCaptcha: () => globalThis.loginFixture.captcha.request(),
    getTwoFactorLoginFlag: () => globalThis.loginFixture.flag.request(),
  };`,
  '/@/utils/error-reporting-utils': 'export const errorReporter = { captureError(error) { globalThis.loginFixture.errors.push(error); } };',
};
registerHooks({
  resolve(name, context, next) {
    if (name === '/@/views/auth/login/login-challenges') return { shortCircuit: true, url: challengesUrl.href };
    if (Object.hasOwn(stubs, name)) return { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stubs[name]) };
    return next(name, context);
  },
});
const { prefetchLoginChallenges, useLoginChallenges } = await import(challengesUrl);
const { loginRouters } = await import('../src/router/routes/login-routes.ts');
const flush = () => new Promise((resolve) => setImmediate(resolve));
const challenge = (id) => ({ captchaUuid: id, captchaBase64Image: 'synthetic-image-' + id, expireSeconds: 65 });

function requestQueue() {
  const calls = [];
  return { calls, request: () => new Promise((resolve, reject) => calls.push({ respond: (data) => resolve({ data }), reject })) };
}

function fixture() {
  globalThis.loginFixture = { captcha: requestQueue(), flag: requestQueue(), errors: [] };
  return globalThis.loginFixture;
}

test('the login guard starts both requests once, only after the global guard admits navigation', async (t) => {
  const { captcha, flag } = fixture();
  const component = { render: () => null };
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ ...loginRouters[0], component }, { path: '/home', component }],
  });
  let authenticated = true;
  router.beforeEach((to) => { if (authenticated && to.path === '/login') return '/home'; });
  await router.push('/login');
  assert.equal(captcha.calls.length, 0);
  assert.equal(flag.calls.length, 0);
  authenticated = false;
  await router.push('/login');
  assert.equal(captcha.calls.length, 1);
  assert.equal(flag.calls.length, 1);
  const scope = effectScope();
  t.after(() => scope.stop());
  const page = scope.run(() => useLoginChallenges(router.currentRoute.value.meta));
  await page.refreshCaptcha();
  assert.equal(captcha.calls.length, 1);
  flag.calls[0].respond(true);
  await flush();
  assert.equal(page.emailCodeShowFlag.value, true);
  assert.equal(page.captcha.value, undefined);
  captcha.calls[0].respond(challenge('first'));
  await flush();
  assert.deepEqual(page.captcha.value, challenge('first'));
  const refreshed = page.refreshCaptcha();
  await page.refreshCaptcha();
  assert.equal(captcha.calls.length, 2);
  captcha.calls[1].respond(challenge('manual'));
  await refreshed;
  assert.deepEqual(page.captcha.value, challenge('manual'));
});

test('a failed initial request can be retried, leaving the view discards responses and refresh timers', async (t) => {
  const { captcha, flag, errors } = fixture();
  t.mock.timers.enable({ apis: ['Date', 'setTimeout'], now: 1000 });
  const scope = effectScope();
  const page = scope.run(() => useLoginChallenges({}));
  captcha.calls[0].reject(new Error('synthetic error'));
  flag.calls[0].respond(false);
  await flush();
  assert.equal(page.captcha.value, undefined);
  assert.equal(page.emailCodeShowFlag.value, false);
  assert.equal(errors.length, 1);
  assert.equal(page.captchaFailed.value, true);
  const request = page.refreshCaptcha();
  captcha.calls[1].respond(challenge('retry'));
  await request;
  assert.equal(page.captchaFailed.value, false);
  t.mock.timers.tick(60000);
  assert.equal(captcha.calls.length, 3);
  scope.stop();
  captcha.calls[2].respond(challenge('late'));
  await flush();
  t.mock.timers.tick(120000);
  assert.equal(captcha.calls.length, 3);
  assert.deepEqual(page.captcha.value, challenge('retry'));
  const next = effectScope();
  t.after(() => next.stop());
  const newPage = next.run(() => useLoginChallenges({}));
  assert.equal(newPage.captcha.value, undefined);
  assert.equal(captcha.calls.length, 4);
  assert.equal(flag.calls.length, 2);
});

test('an expired prefetch or abandoned navigation cannot supply the next challenge', async (t) => {
  const { captcha, flag } = fixture();
  t.mock.timers.enable({ apis: ['Date', 'setTimeout'], now: 1000 });
  prefetchLoginChallenges({});
  const route = {};
  prefetchLoginChallenges(route);
  captcha.calls[0].respond(challenge('abandoned'));
  captcha.calls[1].respond(challenge('expired'));
  flag.calls[0].respond(true);
  flag.calls[1].respond(false);
  await flush();
  t.mock.timers.tick(65000);
  const scope = effectScope();
  t.after(() => scope.stop());
  const page = scope.run(() => useLoginChallenges(route));
  await flush();
  assert.equal(page.captcha.value, undefined);
  assert.equal(page.emailCodeShowFlag.value, false);
  t.mock.timers.tick(0);
  assert.equal(captcha.calls.length, 3);
  captcha.calls[2].respond(challenge('fresh'));
  await flush();
  assert.deepEqual(page.captcha.value, challenge('fresh'));
});
