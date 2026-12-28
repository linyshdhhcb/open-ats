import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { applicable, copyBody, revisionBody, templateBody } from '../src/views/opening/jd-policy.ts';
import { canRevise } from '../src/views/opening/opening-policy.ts';

const grant = { employeeId: 13, assignmentId: 9, roleCode: 'R04', companyId: 1, departmentId: 8, status: 'ACTIVE',
  actions: ['OPENING_REVISE_JD', 'OPENING_READ', 'OPENING_CONFIDENTIAL_READ'] };
const company = { companyId: 1, departmentIds: [8, 10], assignments: [grant] };
const opening = { openingId: 4, version: 9, ownerEmployeeId: 13, ownerAssignmentId: 9, departmentId: 8, companyId: 1,
  confidential: true, allowedActions: ['OPENING_REVISE_JD'] };
const content = { bodyFormat: 'MARKDOWN', responsibilities: '## 职责', requirements: '经验' };
const template = { companyId: 1, departmentId: 8, templateId: 6, revisionNo: 2, name: '名称', status: 'ACTIVE', ...content };
const draft = { name: '修订', scope: 'DEPARTMENT', departmentId: 8 };

test('A05: revision requires opening access, the same confidential grant, and server capability', () => {
  assert.equal(canRevise(company, 13, opening), true);
  assert.equal(canRevise(company, 13, { ...opening, allowedActions: [] }), false);
  assert.equal(canRevise(company, 14, opening), false);
  for (const action of grant.actions) {
    const split = [{ ...grant, actions: grant.actions.filter(a => a !== action) }, { ...grant, assignmentId: 10 }];
    assert.equal(canRevise({ ...company, assignments: split }, 13, opening), false);
  }
});

test('A05: copy is detached; submission preserves the specific source version and rejects invalid templates', () => {
  const source = { ...template };
  const body = copyBody(source);
  assert.deepEqual(body, content);
  body.requirements = '更新要求';
  const sent = revisionBody(opening, body, source, 'original');
  source.revisionNo++;
  body.requirements = '';
  assert.deepEqual(sent, { ...content, requirements: '更新要求', templateRevisionNo: 2, templateId: 6,
    openingId: 4, expectedVersion: 9, requestId: 'original' });
  assert.equal(applicable(opening, { ...template, departmentId: null }), true);
  for (const change of [{ departmentId: 10 }, { companyId: 2 }, { status: 'DISABLED' }, { revisionNo: 0 }])
    assert.equal(typeof revisionBody(opening, content, { ...template, ...change }, 'r'), 'string');
  assert.ok(!('templateId' in revisionBody(opening, content, undefined, 'r')));
});

test('A35: explicit scopes, locked revisions and immutable disable body', () => {
  for (const change of [{ departmentId: undefined }, { departmentId: 10 }, { departmentId: 11 },
    { departmentId: undefined, scope: 'COMPANY' }, { scope: undefined }])
    assert.equal(typeof templateBody(company, { ...draft, ...change }, content, template, false, 'r'), 'string');
  const create = templateBody(company, { scope: 'COMPANY', name: '公司模板' }, content, undefined, false, 'c');
  assert.equal(create.expectedVersion, 0);
  assert.equal(create.scope, 'COMPANY');
  const disabled = templateBody(company, draft, { ...content, requirements: '禁止更改' }, template, true, 'd');
  assert.equal(disabled.status, 'DISABLED');
  assert.equal(disabled.name, template.name);
  assert.equal(disabled.requirements, content.requirements);
  assert.equal(disabled.expectedVersion, 2);
  assert.equal(typeof templateBody(company, draft, content, { ...template, status: 'DISABLED' }, false, 'x'), 'string');
});

test('A05/A35: JD formatting stays text-only, no embedded HTML, external content or invalid formats', () => {
  for (const change of [{ bodyFormat: 'HTML' }, { requirements: 'x'.repeat(20001) }, { responsibilities: '   ' }])
    assert.equal(typeof revisionBody(opening, { ...content, ...change }, undefined, 'r'), 'string');
  for (const path of ['opening/components/jd-content.vue', 'candidate/components/resume-markdown.vue']) {
    const source = readFileSync(new URL('../src/views/' + path, import.meta.url), 'utf8');
    assert.doesNotMatch(source, /v-html|innerHTML|<img\b|<iframe\b|:href=/i);
  }
});
