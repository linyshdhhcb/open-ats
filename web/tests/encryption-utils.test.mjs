import assert from 'node:assert/strict';
import test from 'node:test';
import { decryptData, encryptData } from '../src/utils/encryption-utils.ts';

// Frozen outputs from the previous client, for synthetic text and JSON.
const fixtures = [
  ['sample', 'sample', 'OTQ5M2M2MWQ2ZTc2NTA5ZDY1YmZhZDI4Yjg3ZDFhMzA='],
  [{ label: '示例' }, '{"label":"示例"}',
    'MTAwY2JmNjlmYjVmMWVmMWVhZGEyZDU2NDBlMjQyZDY0MTEzZmI4NWE3NjE0MmViMDE2MzFjNDkyMjFkMjFhNg=='],
  ['abcdefghijklmnop', 'abcdefghijklmnop',
    'MTQ1MGI2NWE4MGI4MzUwMzVlYzU4N2QxMTA2ZjBmODJmNjg4ZGZiNzRlMmU5MDg4ZjNkYWE2MGM3OGQyMTQ0Mg=='],
];

test('reads legacy ciphertext and writes the same bytes, including a full padding block', () => {
  for (const [value, plaintext, ciphertext] of fixtures) {
    assert.equal(decryptData(ciphertext), plaintext);
    assert.equal(encryptData(value), ciphertext);
  }
});

test('preserves empty values, Unicode and the existing JSON string escaping', () => {
  for (const value of ['', 0, false, null, undefined]) assert.equal(encryptData(value), null);
  assert.equal(decryptData(''), null);
  for (const value of ['\uFEFF标题', '招聘🙂', '"quoted"\r\n\\', 'x'.repeat(65)]) {
    assert.equal(decryptData(encryptData(value)), JSON.stringify(value).slice(1, -1));
  }
});

test('rejects malformed Base64, non-hex text and incomplete SM4 blocks', () => {
  for (const invalid of ['%', btoa('not hex'), btoa('00')]) {
    assert.throws(() => decryptData(invalid));
  }
});
