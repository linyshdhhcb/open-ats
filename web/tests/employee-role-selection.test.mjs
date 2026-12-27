import assert from 'node:assert/strict';
import test from 'node:test';
import { employeeRoles, roleChanges } from '../src/views/organization/employee/components/employee-role-selection.ts';

const row = { roleIdList: [1, 2], roleNameList: ['Existing', 'Other'] };
const initial = employeeRoles(row, true);
const assignable = [{ roleId: 3, roleName: 'Option' }];
const edit = { initial, assignable, selected: [1, 2], canAdd: true, canRemove: true };

test('a hidden or incomplete membership projection cannot become a replacement list', () => {
  for (const hidden of [employeeRoles(row, false), employeeRoles({}, true), employeeRoles({ ...row, roleNameList: [] }, true)]) {
    assert.equal(hidden, undefined);
    assert.deepEqual(roleChanges({ ...edit, initial: hidden, selected: [3] }), {});
  }
  assert.deepEqual(employeeRoles({ roleIdList: [], roleNameList: [] }, true), []);
});

test('profile-only edits omit roleIdList even if the order changed or options failed to load', () => {
  assert.deepEqual(roleChanges({ ...edit, selected: [2, 1], assignable: [] }), {});
  assert.deepEqual(roleChanges({ ...edit, canAdd: false, canRemove: false, selected: [] }), {});
});

test('creation may omit roles or select only assignable options', () => {
  const create = { ...edit, initial: employeeRoles(undefined, false), canRemove: false };
  assert.deepEqual(roleChanges({ ...create, selected: [] }), {});
  assert.deepEqual(roleChanges({ ...create, selected: [3, 3, 4] }), { roleIdList: [3] });
  assert.deepEqual(roleChanges({ ...create, canAdd: false, selected: [3] }), {});
});

test('add-only editing retains existing roles outside the delegate options', () => {
  assert.deepEqual(roleChanges({ ...edit, canRemove: false, selected: [3] }), { roleIdList: [1, 2, 3] });
  assert.deepEqual(roleChanges({ ...edit, selected: [2, 3] }), { roleIdList: [2, 3] });
  assert.deepEqual(roleChanges({ ...edit, initial: [{ roleId: 1, roleName: null }], selected: [3] }), { roleIdList: [1, 3] });
});

test('when adding is disabled only an explicit allowed removal can change membership', () => {
  const removal = { ...edit, canAdd: false };
  assert.deepEqual(roleChanges({ ...removal, selected: [1, 2, 3] }), {});
  assert.deepEqual(roleChanges({ ...removal, selected: [2, 3] }), { roleIdList: [2] });
  assert.deepEqual(roleChanges({ ...removal, selected: [] }), { roleIdList: [] });
});
