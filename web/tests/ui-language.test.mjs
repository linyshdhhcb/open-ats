import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';

const root = fileURLToPath(new URL('../src/', import.meta.url));
const readCatalog = name => JSON.parse(readFileSync(join(root, 'i18n', 'lang', name, 'ui.json'), 'utf8'));

test('English and Traditional Chinese include translations for every literal UI lookup', () => {
  const english = readCatalog('en-US');
  const traditional = readCatalog('zh-TW');
  assert.deepEqual(Object.keys(english).sort(), Object.keys(traditional).sort());
  for (const catalog of [english, traditional]) {
    for (const [key, value] of Object.entries(catalog)) assert.ok(value.trim(), key);
  }
  for (const name of readdirSync(root, { recursive: true })) {
    if (!/\.(vue|ts)$/.test(name)) continue;
    const text = readFileSync(join(root, name), 'utf8');
    for (const [, label] of text.matchAll(/\bui\('([^'\n]+)'\)/g)) {
      if (/\p{Script=Han}/u.test(label)) assert.ok(Object.hasOwn(english, label), name + ' — ' + label);
    }
  }
});

