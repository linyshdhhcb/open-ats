export type LifecycleAction = 'close' | 'reopen' | 'resolveDisposition' | 'reassignDisposition';
export type WorkKind = 'APPLICATION' | 'PAUSE' | 'INTERVIEW' | 'CASE' | 'DRAFT' | 'OFFER';
export type DispositionDecision = 'CONTINUE' | 'RESOLVED' | 'TRANSFERRED';
export type DispositionStatus = 'PENDING' | 'RESOLVED';

export interface CloseKey {
  openingId: number;
  periodId: number;
  expectedVersion: number;
}
export interface ObjectKey {
  objectType: WorkKind;
  objectId: number;
  objectVersion?: number;
  objectDigest?: string;
}
export interface CloseItem extends ObjectKey {
  state: string;
  decisionOptions: DispositionDecision[];
  handlerAssignmentId?: number;
  caseId?: number;
}
export interface ClosePreview {
  previewDigest: string;
  blockers: string[];
  disabledModules: string[];
  items: CloseItem[];
}
export interface Disposition extends ObjectKey {
  dispositionId: number;
  periodId: number;
  version: number;
  status: DispositionStatus;
  state?: string;
  decision: DispositionDecision;
  handlerAssignmentId?: number;
  caseId?: number;
  canResolve: boolean;
  canReassign: boolean;
  nextHandlerAssignmentId?: number;
  resolutionRef?: string;
  resolvedAt?: string;
}
export interface Selection extends ObjectKey {
  decision: DispositionDecision;
  handlerAssignmentId?: number;
  caseId?: number;
  resolutionRef?: string;
}
export interface ReopenBody extends CloseKey {
  reason: string;
  requestId: string;
}
export interface CloseBody extends ReopenBody {
  previewDigest: string;
  dispositions: Selection[];
}
export interface DispositionBody extends ReopenBody {
  dispositionId: number;
  resolutionRef?: string;
  nextHandlerAssignmentId?: number;
}
export interface LifecycleReceipt {
  openingId: number;
  periodId: number;
  version: number;
  resultId?: number;
}
