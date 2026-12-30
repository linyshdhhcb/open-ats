export type SourceCode = 'REFERRAL' | 'EVENT' | 'UNKNOWN';
export type Precision = 'DATE' | 'INSTANT';

export type ApplicationStage = string;
export type ApplicationCapability = 'SCHEDULE' | 'DRAFT';

export interface BoardNode {
  screening?: boolean;
  key: string;
  label: string;
  order: number;
  terminal: boolean;
}

export interface BoardFlow {
  flowVersion: number;
  name: string;
  nodes: BoardNode[];
}

export interface VisitKey {
  applicationId: number;
  expectedVersion: number;
  flowVersion: number;
  visitId: number;
}

export type StageAction = 'RETURN' | 'ELIMINATE' | 'REACTIVATE' | 'WITHDRAW' | 'PAUSE' | 'RESUME';
export interface Disposition {
  type: 'INTERVIEW' | 'DRAFT';
  id: number;
  version: number;
  decision: 'KEEP' | 'INVALIDATE';
  handlerAssignmentId?: number;
}
export interface Pause extends VisitKey {
  requestId: string;
  handlerAssignmentId: number;
  reasonCode: string;
  reasonNote?: string;
  reviewDate: string;
  resumeCondition: string;
  dispositions: Disposition[];
}
export interface Resume extends VisitKey {
  requestId: string;
  pauseId: number;
  evidenceRef: string;
}
export interface Eliminate extends VisitKey {
  requestId: string;
  reasonCode: string;
  reason?: string;
}
export interface IntentEvidence {
  evidenceRef: string;
  verifiedAt: string;
}
export interface Withdraw extends Eliminate, IntentEvidence {
  reasonCode: 'WITHDRAW';
}
export interface Reactivate extends VisitKey, IntentEvidence {
  requestId: string;
  targetStage: string;
}

export interface ActionPreview {
  dispositions?: Disposition[];
  handlerAssignmentId?: number;
  resumeCondition?: string;
  reviewDate?: string;
  pauseId?: number;
  withdrawalPending: boolean;
  reasons: AdvanceTarget['reasons'];
  allowed: boolean;
  blockers: string[];
  warnings: string[];
  targets: AdvanceTarget[];
}

export interface ReturnStage extends VisitKey {
  requestId: string;
  targetStage: string;
  reasonCode: string;
  reason?: string;
}

export interface AdvanceTarget {
  targetStage: string;
  label: string;
  reasonRequired: boolean;
  reasons: { code: string; label: string; needsNote: boolean }[];
}

export interface ApplicationReceipt<S extends ApplicationStage = ApplicationStage> {
  flowVersion: number;
  visitId?: number | null;
  stageLabel?: string;
  closedPeriod?: boolean;
  paused?: boolean;
  needsReassignment?: boolean;
  reviewDate?: string;
  pauseId?: number;
  withdrawalPending?: boolean;
  applicationId: number;
  version: number;
  stage: S;
}

export interface StageVisit {
  reasonCode?: string;
  reasonLabel?: string;
  exitRecordedAt?: string;
  exitAction?: string;
  exitReason?: string;
  stageLabel?: string;
  visitId: number;
  stage: ApplicationStage;
  previousStage?: ApplicationStage;
  nextStage?: ApplicationStage;
  enteredAt: string;
  exitedAt?: string;
  pausedSeconds?: number;
  netSeconds?: number;
  pauses?: { pauseId: number; startedAt: string; endedAt?: string; endRecordedAt?: string; endedBy?: number; reviewDate: string; reasonCode: string;
    reasonNote?: string; resumeCondition?: string; endKind?: string }[];
  durationSeconds: number;
  flowVersion: number;
  reason?: string;
}

export interface BoardCard extends ApplicationReceipt<ApplicationStage> {
  openingId: number;
  name: string;
  appliedDate: string;
  enteredAt?: string | null;
  canAdvance: boolean;
  allowedActions?: string[];
  terminalVisitId?: number | null;
  targets: AdvanceTarget[];
  waiverTargets?: AdvanceTarget[];
  missingReviews?: { roundNo: number; participationId: number; version: number; reviewerName: string }[];
  /** UI provenance from the capability-filtered candidate list, never sent to mutation endpoints. */
  eligibleFor?: ApplicationCapability;
}

export interface AdvanceApplication {
  reviewWaivers?: { participationId: number; version: number; reason: string }[];
  applicationId: number;
  targetStage: ApplicationStage;
  flowVersion?: number;
  visitId?: number;
  reasonCode?: string;
  expectedVersion: number;
  requestId: string;
  reason?: string;
}

export interface ResumeSummary extends ApplicationReceipt<ApplicationStage> {
  openingId: number;
  name: string;
  resumeVersion: number;
  sourceCode: SourceCode | 'CAREERS';
  sourceName: string;
  appliedDate: string;
  precision: Precision;
}

export interface ApplicationDetail extends ResumeSummary {
  portalReview?: boolean;
  terminalAt?: string;
  terminalRecordedAt?: string;
  phone?: string;
  email?: string;
  resumeText?: string;
  attached?: boolean;
  bodyFormat?: 'PLAIN' | 'MARKDOWN';
  appliedAt?: string;
  acceptedAt: string;
  createdAt: string;
  entryMode: 'HR_MANUAL' | 'CAREERS';
  formSnapshot?: string;
  history: StageVisit[];
}

export interface Registration {
  openingId: number;
  name: string;
  phone?: string;
  email?: string;
  resumeText: string;
  assetId?: string;
  bodyFormat?: 'PLAIN' | 'MARKDOWN';
  sourceCode: SourceCode;
  intentConfirmed: true;
  evidenceRef: string;
  appliedDate: string;
  precision: Precision;
  appliedAt?: string;
  reuseApplicationId?: number;
  requestId: string;
}
