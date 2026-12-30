import test from 'node:test';
import assert from 'node:assert/strict';
import { displayText, publicUrl } from '../src/views/opening/site-brand.ts';

test('brand translations preserve the enterprise default and never invent consent', () => {
  for (const field of ['name','intro','headline','footer','about']) {
    const site = { [field]: '默认', [field+'En']: 'English', [field+'Tw']: '繁體' };
    assert.equal(displayText(site,field,'zh_TW'), '繁體');
    delete site[field+'Tw'];
    assert.equal(displayText(site,field,'zh_TW'), '默认');
    assert.equal(displayText(site,field,'en_US'), 'English');
    assert.equal(displayText({},field,'zh_CN'), '');
  }
});
test('offline assets and private endpoints', () => {
  global.location = { origin: 'http://localhost' };
  for (const url of ['/api/file', '//bad.invalid/x', 'javascript:alert(1)', '/portal/account', '/brand/../api/f', 'https://x@y.test/']) {
    assert.equal(publicUrl(url), undefined);
  }
  assert.equal(publicUrl('/careers/team.png'), 'http://localhost/careers/team.png');
});
