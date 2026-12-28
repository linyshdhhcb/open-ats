import test from 'node:test';
import assert from 'node:assert/strict';
import { edgeFor, nextCode, permittedFlow, selectable, validateFlow } from '../src/views/application/flow-policy.ts';
import { canBindFlow, canChooseFlow } from '../src/views/opening/opening-policy.ts';
import { resumeAccess } from '../src/views/candidate/resume-policy.ts';

const flow = { companyId: 1, flowRevisionId: 12, flowVersion: 2, status: 'PUBLISHED' };
const grant = { employeeId: 7, assignmentId: 5, roleCode: 'R04', status: 'ACTIVE', companyId: 1, departmentId: 4,
  actions: ['OPENING_READ', 'OPENING_CREATE', 'OPENING_BIND_FLOW', 'APPLICATION_REGISTER', 'APPLICATION_READ', 'RESUME_READ'],
  fields: [] };
const company = { companyId: 1, departmentIds: [4], assignments: [grant] };
const opening = { ...flow, openingId: 9, intakeStatus: 'ACCEPTING', ownerEmployeeId: 7, ownerAssignmentId: 5, departmentId: 4,
  allowedActions: ['OPENING_BIND_FLOW'] };

test('A36: flow read, editing, publishing and retirement are separate company and menu decisions', () => {
  const actions = ['FLOW_READ', 'FLOW_EDIT', 'FLOW_PUBLISH', 'FLOW_RETIRE'];
  const draft = { ...flow, status: 'DRAFT' };
  for (const [row, op, code] of [[draft, 'publish', 'FLOW_PUBLISH'], [draft, 'edit', 'FLOW_EDIT'], [flow, 'retire', 'FLOW_RETIRE']]) {
    assert.equal(permittedFlow(row, 1, op, actions, () => true), true);
    assert.equal(permittedFlow(row, 1, op, actions.filter(x => x !== code), () => true), false);
    assert.equal(permittedFlow(row, 2, op, actions, () => true), false);
    assert.equal(permittedFlow(row, 1, op, actions, name => name === 'application:flowRead'), false);
  }
  assert.equal(permittedFlow(flow, 1, 'edit', actions, () => true), false);
  assert.equal(permittedFlow({ ...flow, flowVersion: 1 }, 1, 'retire', actions, () => true), false);
});

test('A07: only published company versions bind, read access remains for prior applications and new intake requires a valid version', () => {
  assert.equal(selectable(flow, 1), true);
  assert.equal(selectable(flow, 2), false);
  for (const status of ['DRAFT', 'RETIRED']) assert.equal(selectable({ ...flow, status }, 1), false);
  assert.equal(canChooseFlow(company, 7, 4), true);
  assert.equal(canBindFlow(company, 7, opening), true);
  assert.equal(canBindFlow(company, 7, { ...opening, allowedActions: [] }), false);
  assert.equal(canBindFlow(company, 7, { ...opening, confidential: true }), false);
  const split = { ...company, assignments: [{ ...grant, actions: ['OPENING_CREATE'] }, { ...grant, actions: ['OPENING_BIND_FLOW'] }] };
  assert.equal(canChooseFlow(split, 7, 4), false);
  assert.equal(canBindFlow(split, 7, opening), false);
  for (const flowVersion of [1, 2, undefined]) {
    const rights = resumeAccess(company, 7, { ...opening, flowVersion }, true, true);
    assert.equal(rights.read, true);
    assert.equal(rights.register, flowVersion === 1 || flowVersion === 2);
  }
});

function graph() {
  const keys = ['SCREENING', 'INTERVIEW', 'WAIT_RESPONSE', 'PENDING_ARRIVAL', 'REJECTED', 'ARRIVED'];
  const nodes = keys.map((key, i) => ({
    key, label: key, order: i + 1, start: i === 0, terminal: i >= 4,
    capabilities: i === 0 ? ['ADVANCE'] : i === 1 ? ['INTERVIEW', 'DRAFT', 'ISSUE'] : [],
  }));
  const edges = [
    edgeFor('ADVANCE', 'SCREENING', 'INTERVIEW'), edgeFor('ISSUE', 'INTERVIEW'),
    { ...edgeFor('ADVANCE', 'WAIT_RESPONSE', 'PENDING_ARRIVAL'), action: 'ACCEPT' },
    { ...edgeFor('ADVANCE', 'WAIT_RESPONSE', 'REJECTED'), action: 'REJECT' },
    { ...edgeFor('ADVANCE', 'PENDING_ARRIVAL', 'ARRIVED'), action: 'ARRIVE' },
  ];
  return { schemaVersion: 1, nodes, edges, reasons: [] };
}

test('A06: valid explicit return needs an earlier destination and a version-local reason', () => {
  const d = graph();
  assert.equal(validateFlow(d, true), undefined);
  const back = edgeFor('RETURN', 'INTERVIEW', 'SCREENING');
  d.edges.push(back);
  assert.match(validateFlow(d, true), /原因/);
  d.reasons.push({ code: 'REASON_1', label: '补充核实', needsNote: true });
  back.reasonCodes.push('REASON_1');
  assert.equal(validateFlow(d, true), undefined);
  assert.equal(nextCode('REASON_', ['REASON_1', 'REASON_3']), 'REASON_2');
  back.from = 'SCREENING';
  back.to = 'INTERVIEW';
  assert.match(validateFlow(d, true), /前序/);
});

test('A06: missing start, duplicate key, unreachable response, forward cycle and orphan node rejected', () => {
  for (const mutate of [
    d => { d.nodes[0].start = false; },
    d => { d.nodes[1].key = d.nodes[0].key; },
    d => d.edges.splice(2, 1),
    d => d.nodes[0].capabilities.push('DRAFT'),
    d => d.nodes[0].capabilities.push('DRAFT', 'ISSUE'),
    d => d.edges.push(edgeFor('ADVANCE', 'INTERVIEW', 'SCREENING')),
    d => d.nodes.push({ ...d.nodes[0], key: 'EXTRA', order: 7, start: false }),
  ]) {
    const d = graph();
    mutate(d);
    assert.equal(typeof validateFlow(d, true), 'string');
  }
});
