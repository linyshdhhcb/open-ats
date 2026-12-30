import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';
import { stageLabels } from '../src/utils/application-stage-utils.ts';
import { ownerBoard, advanceBody } from '../src/views/application/board-policy.ts';
import { resumeAccess, registrationBody } from '../src/views/candidate/resume-policy.ts';
import { interviewAccess } from '../src/views/interview/interview-policy.ts';
import { scheduleBody } from '../src/views/interview/schedule-policy.ts';
import { permitted } from '../src/views/offer/work-policy.ts';
import { offerAccess, draftBody } from '../src/views/offer/offer-policy.ts';

const owner = {
  employeeId: 14, assignmentId: 30, roleCode: 'R04', status: 'ACTIVE', companyId: 1, departmentId: 3,
  actions: ['OPENING_READ', 'APPLICATION_READ', 'APPLICATION_ADVANCE', 'RESUME_READ', 'APPLICATION_REGISTER',
    'INTERVIEW_SCHEDULE', 'OFFER_READ', 'OFFER_CREATE', 'SALARY_WRITE'],
  fields: ['CONTACT'],
};
const company = { companyId: 1, departmentIds: [3], assignments: [owner] };
const job = { flowVersion: 1, intakeStatus: 'ACCEPTING', openingId: 55, ownerEmployeeId: 14, ownerAssignmentId: 30, companyId: 1, departmentId: 3,
  seats: [{ seatId: 123, status: 'OPEN', groupCode: 'IDLE', available: true, frozen: false, anomaly: false }] };

test('V02-T01: the same effective grant governs resume, board, scheduling and drafting after handoff', () => {
  function scopes(context, opening) {
    return [
      resumeAccess(context, 14, opening, true, true).register,
      ownerBoard(context, 14, opening, true, true)?.advance === true,
      interviewAccess(context, 14).owns(opening),
      offerAccess(context, 14).owns(opening),
    ];
  }
  const denied = [false, false, false, false];
  assert.deepEqual(scopes(company, job), [true, true, true, true]);
  assert.deepEqual(scopes(company, { ...job, companyId: 2 }), denied);
  assert.deepEqual(scopes(company, { ...job, ownerAssignmentId: 31 }), denied);
  for (const status of ['REVOKED', 'EXPIRED']) {
    const other = { ...owner, assignmentId: 32 };
    const context = { ...company, assignments: [{ ...owner, status }, other] };
    assert.deepEqual(scopes(context, job), denied);
    assert.deepEqual(scopes(context, { ...job, openingId: 56, ownerAssignmentId: 32 }), [true, true, true, true]);
  }
});

test('V02-T01: current transitions and interview commands preserve the source application version', () => {
  const board = ownerBoard(company, 14, job, true, true);
  const grants = offerAccess(company, 14);
  const times = { zoneId: 'Asia/Shanghai', startLocal: '2030-08-01T09:00:00', endLocal: '2030-08-01T10:00:00',
    startOffset: '', endOffset: '', location: 'A' };
  for (const [stage, label] of Object.entries({ SCREENING: '初筛', INTERVIEW: '面试', WAIT_RESPONSE: '待回应',
    PENDING_ARRIVAL: '待入职', REJECTED: '已拒绝', ARRIVED: '已到岗' })) {
    assert.equal(stageLabels[stage], label);
    const card = { applicationId: 81, openingId: 55, stage, version: 7, flowVersion: 1, visitId: 12,
      canAdvance: stage === 'SCREENING',
      targets: stage === 'SCREENING' ? [{ targetStage: 'INTERVIEW', reasonRequired: false, reasons: [] }] : [] };
    const advance = advanceBody(board, card, '', 'advance-1');
    assert.deepEqual(advance, stage === 'SCREENING' ?
      { applicationId: 81, expectedVersion: 7, targetStage: 'INTERVIEW', requestId: 'advance-1', flowVersion: 1, visitId: 12 } : undefined);
    const schedule = scheduleBody(times, { ...card, eligibleFor: 'SCHEDULE' }, 55, 15, 'schedule-1');
    const draft = draftBody(grants, job, { ...card, eligibleFor: 'DRAFT' }, 123, { amount: '100', currency: 'CNY', period: 'MONTH' }, 'draft-1');
    if (stage === 'INTERVIEW') {
      for (const body of [schedule, draft]) {
        assert.equal(body.applicationId, 81);
        assert.equal(body.expectedVersion, 7);
      }
    } else {
      assert.equal(typeof schedule, 'string');
      assert.equal(typeof draft, 'string');
    }
  }
});

test('V02-T01: PDF paths stay application-scoped and identical retries preserve the material reference', async t => {
  const stub = 'export const getRequest = url => ["GET", url]; export const postRequest = (url, body) => ["POST", url, body];';
  const hooks = registerHooks({
    resolve(name, context, next) {
      return name === '/@/api/http-client' ?
        { shortCircuit: true, url: 'data:text/javascript,' + encodeURIComponent(stub) } : next(name, context);
    },
  });
  t.after(() => hooks.deregister());
  const { applicationApi } = await import('../src/api/application/application-api.ts');
  const upload = { openingId: 55, name: 'synthetic.pdf', pdf: 'JVBERi0=' };
  assert.deepEqual(applicationApi.upload(upload), ['POST', '/application/upload', upload]);
  const draft = { assetId: 'b3dae43f-4282-4553-a8e8-8c566f5dd158', resumeText: '# Synthetic', bodyFormat: 'MARKDOWN',
    name: 'Synthetic', email: 'test@example.invalid', phone: '', sourceCode: 'EVENT', appliedDate: '2025-01-20',
    precision: 'DATE', evidenceRef: 'fixture', intentConfirmed: true };
  const rights = resumeAccess(company, 14, job, true, true);
  const submit = access => registrationBody(draft, 55, access, undefined, 'register-1', Date.UTC(2025, 0, 21));
  const first = submit(rights);
  assert.equal(first.assetId, draft.assetId);
  assert.equal(first.bodyFormat, 'MARKDOWN');
  assert.deepEqual(applicationApi.register(submit(rights)), ['POST', '/application/register', first]);
  assert.equal(typeof submit({ ...rights, contact: false }), 'string');
  assert.deepEqual(applicationApi.original(81, 'preview'), ['GET', '/application/preview/81']);
  assert.deepEqual(applicationApi.original(81, 'download'), ['GET', '/application/download/81']);
});

test('V02-T01: five seat outcomes are distinguished by the current occupation and response', () => {
  const access = offerAccess({ ...company, assignments: [{ ...owner, actions: [
    ...owner.actions, 'OFFER_RESPOND', 'OFFER_RELEASE', 'OFFER_ARRIVAL',
  ] }] }, 14);
  const flags = { canRespond: true, canRelease: true, canConfirmArrival: true };
  const rows = [
    ['OPEN', { status: 'REJECTED', responseId: 1, workStatus: 'RELEASED' }, []],
    ['OCCUPIED', { status: 'ISSUED', issueSeq: 1 }, ['respondOffline']],
    ['OCCUPIED', { status: 'REJECTED', responseId: 2, workStatus: 'PENDING_RELEASE' }, ['confirmRelease']],
    ['OCCUPIED', { status: 'ACCEPTED', responseId: 3, workStatus: 'PENDING_ARRIVAL', onboardingId: 4 }, ['confirmArrival']],
    ['FILLED', { status: 'ACCEPTED', responseId: 5, workStatus: 'ARRIVED', onboardingId: 6 }, []],
  ];
  const actions = ['respondOffline', 'confirmRelease', 'confirmArrival'];
  for (const [status, offer, expected] of rows) {
    const opening = { ...job, seats: [{ ...job.seats[0], status }] };
    const card = { flowVersion: 1, visitId: 13, eligibleFor: 'DRAFT', applicationId: 82, openingId: 55, stage: 'INTERVIEW', version: 2 };
    const draft = draftBody(access, opening, card, 123, { amount: '100', currency: 'CNY', period: 'MONTH' }, 'new-draft');
    assert.equal(typeof draft === 'object', status === 'OPEN');
    const row = { ...flags, ...offer, occupationId: 1234 };
    assert.deepEqual(actions.filter(action => permitted(action, access, row)), expected);
    assert.deepEqual(actions.filter(action => permitted(action, access, { ...row, occupationId: undefined })), []);
    assert.deepEqual(actions.filter(action => permitted(action, offerAccess(company, 14), row)), []);
  }
});
