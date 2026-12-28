import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { build } from 'vite';

// A preview must not inherit the developer's API host or local environment files.

const { output } = await build({
  mode: 'production',
  envFile: false,
  define: { 'import.meta.env.VITE_APP_API_URL': JSON.stringify('/api') },
  base: '/',
  build: { sourcemap: false },
  plugins: [{
    name: 'openats-preview',
    configResolved(config) {
      assert.equal(config.define['import.meta.env.VITE_APP_API_URL'], JSON.stringify('/api'));
      assert.equal(config.isProduction, true);
    },
  }],
});

const root = resolve('dist');
for (const entry of ['index.html', 'careers.html']) {
  const html = readFileSync(resolve(root, entry), 'utf8');
  const assets = [...html.matchAll(/(?:src|href)="([^"]+)"/g)].map(match => match[1]);
  assert.ok(assets.some(path => path.endsWith('.js')), 'Missing entry script');
  for (const path of assets) {
    assert.match(path, /^\/[\w@./-]+$/);
    assert.ok(!path.includes('..') && !path.startsWith('//') && existsSync(resolve(root, path.slice(1))), 'Invalid preview asset');
  }
}

const chunks = output.filter(item => item.type === 'chunk');
for (const page of ['recruiting/assignment-list', 'opening/opening-list', 'candidate/resume-list',
  'application/application-board', 'interview/interview-list', 'offer/offer-list',
  'opening/careers', 'application/candidate-portal', 'application/referral', 'application/report']) {
  const chunk = chunks.find(item => item.moduleIds.some(id => id.endsWith('/src/views/' + page + '.vue')));
  assert.ok(chunk && existsSync(resolve(root, chunk.fileName)), 'Missing page ' + page);
}
assert.ok(!output.some(item => item.fileName.endsWith('.map')), 'Unexpected source maps');
console.log('Preview verified: same-origin /api, local entry assets, assignments, recruiting pages and candidate self-service.');
