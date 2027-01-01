import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { FILE_FOLDER_TYPE_ENUM } from '../src/constants/file/file-enums.ts';
import { MESSAGE_TYPE_ENUM } from '../src/constants/notification/message-enums.ts';
import { actionLabels, grantRoles, grantOptions } from '../src/views/recruiting/assignment-policy.ts';
import catalog from '../src/types/recruiting/recruiting-catalog.generated.json' with { type: 'json' };

test('the grant limit is distinct from the combined role vocabulary and labels exist in both translations', () => {
  assert.equal(catalog.maximumActionsPerGrant, 52);
  const scope = { grantableActions: Object.keys(actionLabels), grantableFields: ['CONTACT', 'SALARY'] };
  const union = new Set(grantRoles.flatMap(role => grantOptions(role, scope).actions));
  assert.equal(union.size, 56);
  assert.equal(union.has('MANAGE_ASSIGNMENTS'), false);
  assert.equal(union.has('BRAND_CONFIG'), false);
  assert.deepEqual([...union].sort(), Object.keys(catalog.actions).sort());
  assert.equal(grantOptions('R02', scope).actions.length, 0);
  assert.equal(grantOptions('R99', scope).actions.length, 0);
  for (const locale of ['en-US', 'zh-TW']) {
    const translations = JSON.parse(readFileSync(new URL('../src/i18n/lang/' + locale + '/ui.json', import.meta.url)));
    const labels = [...Object.values(actionLabels), ...Object.values(catalog.fields), ...catalog.groups.map(item => item.title),
      ...Object.values(catalog.roles).map(item => item.label), ...Object.values(catalog.configuration).map(item => item.label)];
    for (const label of labels) assert.ok(translations[label]?.trim(), locale + ' / ' + label);
  }
});

test('field choices require at least one action on the same role and approved scope', () => {
  const approved = { grantableActions: ['FORM_PUBLISH', 'UNKNOWN'], grantableFields: ['SALARY', 'CONTACT'] };
  for (const role of ['R03', 'R04', 'R09', 'R11']) {
    assert.deepEqual(grantOptions(role, approved), { actions: [], fields: [], sections: [] });
  }
  approved.grantableActions = ['OPENING_READ'];
  assert.deepEqual(grantOptions('R04', approved).fields, ['CONTACT', 'SALARY']);
  assert.deepEqual(grantOptions('R11', approved).fields, []);
  assert.deepEqual(approved.grantableFields, ['SALARY', 'CONTACT']);
});

test('profile writes project editable fields and only the explicit avatar operation sends a file reference', async t => {
  const stub = `
    export const getRequest = () => {};
    export const postEncryptRequest = () => {};
    export const postRequest = (url, params) => ({ url, params });
    export const getDownload = (url, params) => ({ url, params });
    export const getImageBlob = (url, signal, params) => ({ url, params });
  `;
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client'
        ? { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) }
        : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { employeeApi } = await import('../src/api/organization/employee-api.ts');
  const { fileApi } = await import('../src/api/file/file-api.ts');
  const profile = { actualName: 'Synthetic', gender: 1, positionId: null, remark: '', phone: '0000', email: 'test@example.invalid' };
  assert.deepEqual(employeeApi.updateProfile({ ...profile, employeeId: 98, avatar: 'removed', disabledFlag: false,
    loginName: 'display', departmentId: 18, roleIdList: [99] }), { url: '/employee/update/center', params: profile });
  assert.deepEqual(employeeApi.updateAvatar({ avatar: 'fixture' }), { url: '/employee/update/avatar', params: { avatar: 'fixture' } });
  assert.deepEqual(fileApi.avatar(), { url: '/support/file/avatar', params: undefined });
  const file = { url: '/support/file/downLoad', params: { fileKey: 'private-asset' } };
  assert.deepEqual(fileApi.preview('private-asset'), file);
  assert.deepEqual(fileApi.download('private-asset'), file);
  assert.deepEqual(Object.keys(FILE_FOLDER_TYPE_ENUM), ['COMMON']);
  assert.equal(FILE_FOLDER_TYPE_ENUM.COMMON.value, 1);
  assert.deepEqual(Object.keys(MESSAGE_TYPE_ENUM), ['MAIL']);
  assert.equal(MESSAGE_TYPE_ENUM.MAIL.value, 1);
});

test('dedicated collaboration roles never imply access to the resume or compensation', () => {
  const all = { grantableActions: Object.keys(actionLabels), grantableFields: ['CONTACT', 'SALARY'] };
  for (const [role, expected] of Object.entries({
    R06: ['DEPARTMENT_TOTALS'], R07: ['SCREEN_EVALUATE', 'TEAM_COLLABORATE'], R08: ['SCREEN_EVALUATE'],
  })) {
    const options = grantOptions(role, all);
    assert.deepEqual(options.actions, expected);
    assert.deepEqual(options.fields, []);
    assert.deepEqual(grantOptions(role, {}).actions, []);
  }
});
