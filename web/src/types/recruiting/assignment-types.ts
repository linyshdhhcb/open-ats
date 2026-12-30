export type RecruitingAction = 'OPENING_CREATE' | 'OPENING_REASSIGN' | 'OPENING_READ' | 'APPLICATION_READ'
  | 'APPLICATION_REGISTER' | 'APPLICATION_ADVANCE' | 'RESUME_READ' | 'RESUME_REUSE'
  | 'OFFER_RESPOND' | 'OFFER_REASSIGN' | 'OFFER_RELEASE' | 'OFFER_ARRIVAL' | 'ONBOARD_EXPORT'
  | 'OFFER_READ' | 'OFFER_ISSUE' | 'OFFER_CREATE' | 'SALARY_WRITE'
  | 'OFFER_APPROVE' | 'INTERVIEW_RESULT' | 'INTERVIEW_SCHEDULE' | 'INTERVIEW_ATTENDANCE'
  | 'OPENING_CONFIDENTIAL_READ' | 'OPENING_CONFIDENTIALITY' | 'OPENING_BIND_FLOW' | 'OPENING_REVISE_JD'
  | 'OPENING_STOP_INTAKE' | 'OPENING_RESUME_INTAKE' | 'OPENING_FREEZE_SEAT' | 'OPENING_UNFREEZE_SEAT'
  | 'OPENING_CLOSE' | 'OPENING_REOPEN' | 'OPENING_RESOLVE_DISPOSITION' | 'OPENING_REASSIGN_DISPOSITION'
  | 'APPLICATION_RETURN_STAGE' | 'APPLICATION_ELIMINATE' | 'APPLICATION_REACTIVATE' | 'APPLICATION_WITHDRAW'
  | 'APPLICATION_PAUSE' | 'APPLICATION_RESUME' | 'APPLICATION_CASE_READ' | 'APPLICATION_CASE_CREATE'
  | 'APPLICATION_CASE_DECISION' | 'APPLICATION_CORRECT' | 'APPLICATION_METRIC_ADJUST'
  | 'PRIVACY_REGISTER' | 'PRIVACY_ASSIGN' | 'PRIVACY_REVIEW' | 'PRIVACY_EXECUTE' | 'PRIVACY_DOWNLOAD' | 'PRIVACY_POLICY'
  | 'APPLICATION_MIGRATE' | 'APPLICATION_MIGRATE_REVERT' | 'TRANSFER_EXPORT';

export type GrantRole = 'R03' | 'R04' | 'R09' | 'R11';

export interface GrantScope {
  grantableActions?: string[];
  grantableFields?: string[];
}
export type RecruitingField = 'CONTACT' | 'SALARY';

export interface AssignmentReceipt {
  companyId: number;
  assignmentId: number;
  version: number;
}

export interface Assignment extends AssignmentReceipt {
  employeeId: number;
  employeeName: string;
  roleCode: 'R02' | 'R03' | 'R04' | 'R09' | 'R11';
  departmentId: number | null;
  actions: string[];
  fields: string[];
  validUntil: string | null;
  status: 'ACTIVE' | 'REVOKED' | 'EXPIRED' | 'INACTIVE';
}

export interface RecruitingCompany {
  companyId: number;
  companyName: string;
  departmentIds: number[];
  departmentNames?: Record<number, string>;
  assignments: Assignment[];
  configActions?: string[];
}

export interface InitializeRecruiting {
  requestId: string;
  approvalRef: string;
  companyName: string;
  departmentIds: number[];
  adminEmployeeId: number;
}

export interface GrantAssignment {
  roleCode?: GrantRole;
  requestId: string;
  companyId: number;
  employeeId: number;
  departmentId: number | null;
  actions: RecruitingAction[];
  fields: RecruitingField[];
  validUntil: string | null;
  approvalRef: string;
}

export interface RevokeAssignment {
  requestId: string;
  companyId: number;
  assignmentId: number;
  expectedVersion: number;
  reason: string;
}
