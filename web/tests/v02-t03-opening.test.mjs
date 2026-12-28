import assert from 'node:assert/strict';
import test from 'node:test';
import { canChange, canCreateConfidential, withinReadScope } from '../src/views/opening/opening-policy.ts';
import { resumeAccess } from '../src/views/candidate/resume-policy.ts';
import { ownerBoard } from '../src/views/application/board-policy.ts';
import { interviewAccess } from '../src/views/interview/interview-policy.ts';
import { offerAccess } from '../src/views/offer/offer-policy.ts';

const actions = ['OPENING_CREATE', 'OPENING_READ', 'OPENING_REASSIGN', 'OPENING_CONFIDENTIALITY',
  'OPENING_CONFIDENTIAL_READ', 'OPENING_STOP_INTAKE', 'OPENING_RESUME_INTAKE'];
const manager = { employeeId: 14, assignmentId: 30, roleCode: 'R03', status: 'ACTIVE', companyId: 1, departmentId: 3, actions };
const company = (...assignments) => ({ companyId: 1, departmentIds: [3], assignments });
const job = { openingId: 55, ownerEmployeeId: 14, ownerAssignmentId: 30, companyId: 1, departmentId: 3,
  confidential: true, flowVersion: 1, intakeStatus: 'ACCEPTING', allowedActions: actions, availableCount: 0 };
const hr = { ...manager, roleCode: 'R04', fields: ['CONTACT'], actions: [...actions, 'APPLICATION_READ', 'RESUME_READ',
  'APPLICATION_REGISTER', 'RESUME_REUSE', 'INTERVIEW_SCHEDULE', 'OFFER_READ', 'OFFER_CREATE', 'SALARY_WRITE'] };

test('A03/C09: confidential scope and creation cannot combine separate assignments', () => {
  const context = company(manager);
  assert.equal(canCreateConfidential(context, 14, 3), true);
  assert.equal(withinReadScope(context, 14, job), true);
  assert.equal(canChange(context, 14, job, 'reassign'), true);
  for (const grant of [{ ...manager, status: 'EXPIRED' }, { ...manager, departmentId: 2 },
    { ...manager, actions: actions.filter(a => a !== 'OPENING_CONFIDENTIAL_READ') }]) {
    const split = company(grant, { ...manager, assignmentId: 31, actions: ['OPENING_CONFIDENTIAL_READ'] });
    assert.equal(canCreateConfidential(split, 14, 3), false);
    assert.equal(withinReadScope(split, 14, job), false);
  }
  for (const row of [{ ...job, ownerEmployeeId: 99 }, { ...job, ownerAssignmentId: 32 }]) {
    assert.equal(withinReadScope(context, 14, row), false);
    assert.equal(canChange(context, 14, row, 'reassign'), false);
    assert.equal(canChange(context, 14, row, 'setConfidentiality'), false);
    assert.equal(withinReadScope(context, 14, { ...row, confidential: false }), true);
  }
});

test('A03: candidate, board, interview and offer require confidential read on the owner assignment', () => {
  for (const granted of [false, true]) {
    const context = company({ ...hr, actions: hr.actions.filter(a => granted || a !== 'OPENING_CONFIDENTIAL_READ') },
      { ...hr, assignmentId: 31 });
    assert.equal(resumeAccess(context, 14, job, true, true).read, granted);
    assert.equal(!!ownerBoard(context, 14, job, true, true), granted);
    assert.equal(interviewAccess(context, 14).owns(job), granted);
    assert.equal(offerAccess(context, 14).owns(job), granted);
  }
});

test('A04/A34: only explicit intake admits new registrations, even at zero capacity', () => {
  const context = company(hr);
  for (const intakeStatus of ['ACCEPTING', 'STOPPED', 'CLOSED', undefined, 'UNKNOWN']) {
    const row = { ...job, intakeStatus };
    const access = resumeAccess(context, 14, row, true, true);
    assert.equal(access.register, intakeStatus === 'ACCEPTING');
    assert.equal(access.reuse, access.register);
    assert.equal(access.read, true);
    assert.equal(canChange(context, 14, row, 'stopIntake'), intakeStatus === 'ACCEPTING');
    assert.equal(canChange(context, 14, row, 'resumeIntake'), intakeStatus === 'STOPPED');
    assert.equal(canChange(context, 14, { ...row, allowedActions: [] }, 'stopIntake'), false);
    assert.equal(canChange(context, 14, row, 'reassign'), false);
  }
});
