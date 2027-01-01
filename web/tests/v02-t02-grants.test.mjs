import assert from 'node:assert/strict';
import test from 'node:test';
import {
  actionLabels, canManage, canRevoke, configPermissions, effectiveStatus, grantOptions, validateGrant,
} from '../src/views/recruiting/assignment-policy.ts';

const all = {
  grantableActions: [...Object.keys(actionLabels), 'FLOW_PUBLISH', 'UNKNOWN'],
  grantableFields: ['SALARY', 'CONTACT', 'OTHER'],
};
const admin = { companyId: 91, employeeId: 5, roleCode: 'R02', status: 'ACTIVE', actions: ['MANAGE_ASSIGNMENTS'] };
const company = { companyId: 91, assignments: [admin], configActions: ['FLOW_READ', 'FLOW_EDIT', 'UNKNOWN'] };

test('A32 configuration is personal, company-bound, explicit and never offered for delegation', () => {
  assert.deepEqual(configPermissions(company, 5), ['查看流程', '编辑流程']);
  assert.deepEqual(configPermissions(company, 6), []);
  assert.deepEqual(configPermissions({ ...company, companyId: 9 }, 5), []);
  assert.deepEqual(configPermissions({ ...company, configActions: undefined }, 5), []);
  assert.deepEqual(configPermissions({ ...company, assignments: [{ ...admin, status: 'REVOKED' }] }, 5), []);
  for (const role of ['R03', 'R04', 'R09', 'R02']) {
    for (const code of ['MANAGE_ASSIGNMENTS', 'FLOW_PUBLISH', 'UNKNOWN']) {
      assert.ok(validateGrant(role, all, [code], []));
    }
  }
});

test('A33 full role catalogs are grouped once and the approved transfer and privacy actions fit', () => {
  const sizes = { R03: 25, R04: 44, R09: 2 };
  for (const [role, size] of Object.entries(sizes)) {
    const { actions, sections, fields } = grantOptions(role, all);
    assert.equal(actions.length, size);
    assert.equal(new Set(actions).size, size);
    assert.deepEqual(sections.flatMap(group => group.codes).sort(), [...actions].sort());
    assert.ok(actions.every(code => actionLabels[code]));
    assert.equal(validateGrant(role, all, actions, fields), undefined);
    assert.ok(validateGrant(role, all, [...actions, actions[0]], fields));
  }
  const hr = grantOptions('R04', all).actions;
  assert.ok(hr.join(',').length > 320);
  assert.ok(hr.includes('APPLICATION_CORRECT'));
  assert.ok(hr.includes('APPLICATION_METRIC_ADJUST'));
  assert.ok(hr.includes('APPLICATION_MIGRATE_REVERT'));
  assert.ok(hr.includes('PRIVACY_REGISTER'));
  assert.ok(hr.includes('TRANSFER_EXPORT'));
  assert.ok(!hr.includes('PRIVACY_EXECUTE'));
  assert.ok(!grantOptions('R03', all).actions.includes('APPLICATION_MIGRATE'));
  assert.ok(validateGrant('R04', all, ['OPENING_REASSIGN_DISPOSITION'], []));
  assert.ok(validateGrant('R03', all, ['APPLICATION_PAUSE'], []));
  assert.ok(validateGrant('R03', all, ['APPLICATION_ADVANCE'], []));
  assert.ok(validateGrant('R04', all, ['INTERVIEW_RESULT'], []));
});

test('A33 missing, stale or narrower company approval cannot retain actions or fields', () => {
  for (const missing of [undefined, {}, { grantableActions: [] }, { grantableActions: 'OPENING_READ' }]) {
    assert.deepEqual(grantOptions('R04', missing), { actions: [], fields: [], sections: [] });
    assert.ok(validateGrant('R04', missing, ['OPENING_READ'], []));
  }
  const limited = { grantableActions: ['OPENING_READ', 'UNKNOWN'], grantableFields: ['CONTACT'] };
  assert.deepEqual(grantOptions('R04', limited).actions, ['OPENING_READ']);
  assert.equal(validateGrant('R04', limited, ['OPENING_READ'], ['CONTACT']), undefined);
  assert.ok(validateGrant('R04', limited, ['OPENING_READ'], ['SALARY']));
  assert.ok(validateGrant('R04', limited, ['OPENING_READ'], ['CONTACT', 'CONTACT']));
  assert.ok(validateGrant('R04', limited, ['OPENING_READ', 'OPENING_READ'], []));
  assert.ok(validateGrant('R04', limited, ['OPENING_READ', 'OPENING_CLOSE'], []));
  assert.ok(validateGrant('R04', limited, [], []));
});

test('R09 requires result, cannot inherit HR fields or schedule appointments', () => {
  assert.deepEqual(grantOptions('R09', all).fields, []);
  assert.deepEqual(grantOptions('R09', { grantableActions: ['INTERVIEW_ATTENDANCE'] }).actions, []);
  assert.equal(validateGrant('R09', all, ['INTERVIEW_RESULT'], []), undefined);
  assert.ok(validateGrant('R09', all, ['INTERVIEW_ATTENDANCE'], []));
  assert.ok(validateGrant('R09', all, ['INTERVIEW_RESULT'], ['CONTACT']));
  assert.ok(validateGrant('R09', all, ['INTERVIEW_RESULT', 'INTERVIEW_SCHEDULE'], []));
});

test('expired or malformed assignment times cannot grant local management or revocation access', () => {
  const until = '2026-01-01T00:00:00Z';
  const end = Date.parse(until);
  const timed = { ...admin, validUntil: until };
  assert.equal(effectiveStatus(timed, end - 1), 'ACTIVE');
  assert.equal(effectiveStatus(timed, end), 'EXPIRED');
  assert.equal(effectiveStatus({ ...timed, status: 'REVOKED' }, end), 'REVOKED');
  assert.equal(effectiveStatus({ ...timed, validUntil: 'not a date' }), 'INACTIVE');
  assert.equal(canManage({ ...company, assignments: [timed] }, 5, end), false);
  assert.equal(canRevoke({ ...timed, roleCode: 'R04', employeeId: 8, validUntil: '2001-01-01' }, company, 5), false);
});

test('R11 grants are limited to approval and salary together', () => {
  const options = grantOptions('R11', all);
  assert.deepEqual(options.actions, ['OFFER_APPROVE']);
  assert.deepEqual(options.fields, ['SALARY']);
  assert.equal(validateGrant('R11', all, ['OFFER_APPROVE'], ['SALARY']), undefined);
  assert.ok(validateGrant('R11', all, ['OFFER_APPROVE'], []));
  assert.ok(validateGrant('R11', all, ['OFFER_ISSUE'], ['SALARY']));
  assert.ok(validateGrant('R04', all, ['OFFER_APPROVE'], ['SALARY']));
});
