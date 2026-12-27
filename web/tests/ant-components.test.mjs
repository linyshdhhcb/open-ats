import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { registerHooks } from 'node:module';
import { fileURLToPath } from 'node:url';
import test from 'node:test';
import Antd from 'ant-design-vue';
import { createApp } from 'vue';
import { compileScript, parse } from 'vue/compiler-sfc';
import { createMemoryHistory, createRouter } from 'vue-router';
import { installAntComponents } from '../src/plugins/ant-components-plugin.ts';

test('login and root templates resolve their Ant components without installing the workspace UI', () => {
  for (const file of ['App.vue', 'views/auth/login/login.vue', 'views/auth/login/login-form-field.vue']) {
    const path = new URL('../src/' + file, import.meta.url);
    const { descriptor } = parse(readFileSync(path, 'utf8'), { filename: file });
    const { imports } = compileScript(descriptor, { id: file });
    function check(node) {
      if (node.tag?.startsWith('a-')) {
        const name = node.tag.replace(/(?:^|-)([a-z])/g, (_, letter) => letter.toUpperCase());
        assert.equal(imports[name]?.source, 'ant-design-vue', `${file}: ${node.tag}`);
        assert.equal(imports[name].isType, false);
      }
      node.children?.forEach(check);
    }
    check(descriptor.template.ast);
  }
});

test('workspace UI installs after admitted navigation and before the first protected view', async (t) => {
  const modules = {
    '/@/constants/common-constants': '../src/constants/common-constants.ts',
    './ant-components-plugin': '../src/plugins/ant-components-plugin.ts',
    './ant-icons-plugin': '../src/plugins/ant-icons-plugin.ts',
    './ant-icon-common-plugin': '../src/plugins/ant-icon-common-plugin.ts',
  };
  const hooks = registerHooks({
    resolve(specifier, context, next) {
      if (!Object.hasOwn(modules, specifier)) return next(specifier, context);
      return { url: new URL(modules[specifier], import.meta.url).href, shortCircuit: true };
    },
  });
  globalThis.__ANT_ICON_NAMES__ = ['HomeOutlined'];
  t.after(() => { hooks.deregister(); delete globalThis.__ANT_ICON_NAMES__; });
  const { registerWorkspaceUi } = await import('../src/plugins/workspace-ui-plugin.ts');
  const component = { render: () => null };
  for (const loggedInBeforeStartup of [false, true]) {
    let loggedIn = loggedInBeforeStartup;
    const app = createApp(component);
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/home', component }, { path: '/login', component }, { path: '/403', component }],
    });
    router.beforeEach((to) => { if (!loggedIn && to.path !== '/login') return '/login'; });
    registerWorkspaceUi(app, router);
    await router.push('/home');
    if (!loggedIn) {
      assert.equal(router.currentRoute.value.path, '/login');
      assert.equal(app.component('ATable'), undefined);
      assert.equal(app.config.globalProperties.$antIcons, undefined);
      loggedIn = true;
      await router.push('/home');
    }
    assert.equal(router.currentRoute.value.path, '/home');
    assert.ok(app.component('ATable'));
    assert.ok(app.component('HomeOutlined'));
    const icons = app.config.globalProperties.$antIcons;
    await router.push('/403');
    assert.equal(app.config.globalProperties.$antIcons, icons);
    assert.ok(app.component('AResult'));
  }
});

test('Ant Design tags in Vue templates resolve to the original components', () => {
  const app = createApp({}).use(installAntComponents);
  const reference = createApp({}).use(Antd);
  const src = fileURLToPath(new URL('../src/', import.meta.url));
  for (const file of readdirSync(src, { recursive: true }).filter((path) => path.endsWith('.vue'))) {
    const { descriptor } = parse(readFileSync(join(src, file), 'utf8'), { filename: file });
    function check(node) {
      if (node.tag && /^(a-|A[A-Z])/.test(node.tag)) {
        const name = node.tag.replace(/(?:^|-)([a-z])/g, (_, letter) => letter.toUpperCase());
        const actual = app.component(name);
        assert.ok(actual, `${file} uses unregistered <${node.tag}>`);
        assert.equal(actual, reference.component(name), `${file}: ${name}`);
      }
      node.children?.forEach(check);
    }
    if (descriptor.template?.ast) check(descriptor.template.ast);
  }
  for (const key of ['$message', '$notification', '$info', '$success', '$error', '$warning', '$confirm', '$destroyAll']) {
    assert.equal(app.config.globalProperties[key], reference.config.globalProperties[key], key);
  }
});
