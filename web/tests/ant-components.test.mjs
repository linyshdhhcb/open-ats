import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';
import Antd from 'ant-design-vue';
import { createApp } from 'vue';
import { parse } from 'vue/compiler-sfc';
import { installAntComponents } from '../src/plugins/ant-components-plugin.ts';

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
