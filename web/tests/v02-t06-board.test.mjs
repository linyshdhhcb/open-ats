import assert from 'node:assert/strict';
import test from 'node:test';
import { displayStage } from '../src/utils/application-stage-utils.ts';
import { advanceBody, availableTargets, canAdvance, validFlows } from '../src/views/application/board-policy.ts';
import { scheduleBody } from '../src/views/interview/schedule-policy.ts';
import { draftBody } from '../src/views/offer/offer-policy.ts';

const access = { openingId: 7, advance: true };
const reason = { code: 'CHECK', label: '补充复核', needsNote: true };
const target = { targetStage: 'REVIEW', label: '复筛', reasonRequired: true, reasons: [reason] };
const next = { targetStage: 'INTERVIEW', label: '复试', reasonRequired: false, reasons: [] };
const card = { openingId: 7, applicationId: 52, stage: 'CUSTOM', flowVersion: 2, visitId: 19, version: 8,
  canAdvance: true, targets: [target, next] };

test('A07: stage labels come from the bound flow; unknown keys are never reinterpreted as screening', () => {
  const flow = { flowVersion: 2, name: '招聘流程', nodes: [{ key: 'SCREENING', label: '简历复核', order: 1, terminal: false }] };
  assert.equal(validFlows([flow, { ...flow, flowVersion: 1 }]), true);
  assert.equal(validFlows([flow, flow]), false);
  assert.equal(validFlows([{ ...flow, nodes: [...flow.nodes, ...flow.nodes] }]), false);
  assert.equal(displayStage({ stage: 'SCREENING', flowVersion: 1 }), '初筛');
  assert.equal(displayStage({ stage: 'SCREENING', flowVersion: 2, stageLabel: '简历复核' }), '简历复核');
  assert.equal(displayStage({ stage: 'SCREENING', flowVersion: 2 }), '阶段 SCREENING');
  assert.equal(displayStage({ stage: 'NEW', flowVersion: 1 }), '阶段 NEW');
});

test('A08: only server targets are accepted, with exact version, visit and reason constraints', () => {
  const make = (stage, code, text = '') => advanceBody(access, card, text, 'request', stage, code);
  assert.deepEqual(make('REVIEW', 'CHECK', '  已核实  '), {
    applicationId: 52, expectedVersion: 8, flowVersion: 2, visitId: 19, targetStage: 'REVIEW',
    reasonCode: 'CHECK', reason: '已核实', requestId: 'request',
  });
  assert.equal(make('INTERVIEW').targetStage, 'INTERVIEW');
  assert.equal(make(), undefined);
  assert.equal(make('REVIEW'), undefined);
  assert.equal(make('REVIEW', 'CHECK', '  '), undefined);
  assert.equal(make('INTERVIEW', 'CHECK'), undefined);
  assert.equal(make('OTHER'), undefined);
  for (const change of [{ flowVersion: undefined }, { visitId: null }, { targets: [] }, { canAdvance: false },
    { openingId: 6 }, { targets: [{ ...next, targetStage: 'WAIT_RESPONSE' }] }]) {
    assert.equal(canAdvance(access, { ...card, ...change }), false);
  }
  assert.deepEqual(availableTargets({ ...access, advance: false }, card), []);
  const rebound = advanceBody(access, { ...card, visitId: 21 }, '', 'other', 'INTERVIEW');
  assert.equal(rebound.visitId, 21);
});

test('C02: scheduling and drafting use their own filtered list including custom stage cards', () => {
  const times = { zoneId: 'Asia/Shanghai', startLocal: '2030-08-01T09:00:00', endLocal: '2030-08-01T10:00:00',
    startOffset: '', endOffset: '', location: 'A' };
  const job = { openingId: 7, seats: [{ seatId: 3, status: 'OPEN', groupCode: 'IDLE', available: true, frozen: false, anomaly: false }] };
  for (const eligibleFor of ['SCHEDULE', 'DRAFT', undefined]) {
    for (const visitId of [null, 20]) {
      const row = { ...card, visitId, eligibleFor };
      const schedule = scheduleBody(times, row, 7, 5, 'schedule');
      const draft = draftBody({ owns: () => true }, job, row, 3, { amount: '100', currency: 'CNY', period: 'MONTH' }, 'draft');
      assert.equal(typeof schedule === 'object', eligibleFor === 'SCHEDULE' && !!visitId);
      assert.equal(typeof draft === 'object', eligibleFor === 'DRAFT' && !!visitId);
    }
  }
});
