import type { JdRevision } from './jd-types';

export type IntakeStatus = 'ACCEPTING' | 'STOPPED' | 'CLOSED';
export type OpeningCommand = 'reassign' | 'setConfidentiality' | 'stopIntake' | 'resumeIntake';

export interface Opening {
  publishedForms?: { code: string; revision: number; definition: string }[];
  payRequired?: boolean;
  needsReassignment?: boolean;
  flowRevisionId: number;
  flowVersion: number;
  flowName: string;
  confidential: boolean;
  periodId: number;
  periodNo?: number;
  intakeStatus: IntakeStatus;
  effectiveCount: number;
  idleCount: number;
  waitingResponseCount: number;
  pendingArrivalCount: number;
  pendingReleaseCount: number;
  frozenCount: number;
  fullNoticeStatus: 'NONE' | 'PENDING' | 'HANDLED' | 'INVALID';
  fullFactId?: number;
  fullNotifiedAt?: string;
  arrivedCount: number;
  allowedActions: string[];
  openingId: number;
  companyId: number;
  departmentId: number;
  title: string;
  location: string;
  ownerEmployeeId: number;
  ownerAssignmentId: number;
  seatCount: number;
  availableCount: number;
  version: number;
  openedAt: string;
  targetDate?: string | null;
}

export type CapacityAction = 'freezeSeat' | 'unfreezeSeat' | 'ackFullNotice';
export interface CapacityReceipt { openingId: number; version: number; resultId: number; resultVersion: number }
export interface SeatChange extends OpeningChange { periodId: number; seatId: number; expectedSeatVersion: number; freezeId?: number }
export interface FullNoticeChange extends Omit<OpeningChange, 'reason'> { periodId: number; fullFactId: number }

export interface OpeningSeat {
  version: number;
  groupCode: 'IDLE' | 'WAIT_RESPONSE' | 'PENDING_ARRIVAL' | 'PENDING_RELEASE' | 'ARRIVED';
  anomaly: boolean;
  available: boolean;
  frozen: boolean;
  freezeId?: number;
  freezes?: { freezeId: number; startedAt: string; endedAt?: string; endedBy?: number; freezeReason?: string; unfreezeReason?: string }[];
  seatId: number;
  seatNo: number;
  status: 'OPEN' | 'OCCUPIED' | 'FILLED';
  seatType: 'STANDARD';
  ownerEmployeeId: number;
  openedAt: string;
  targetDate?: string | null;
}

export interface OpeningDetail extends Opening {
  periods?: { periodId: number; periodNo: number; openedAt: string; closedAt?: string; closedBy?: number }[];
  jdRevisionNo?: number | null;
  jdHistory?: JdRevision[];
  seats: OpeningSeat[];
  timeline: { command: string; beforeStatus?: string; afterStatus?: string; completedAt: string }[];
}

export interface OpeningReceipt {
  openingId: number;
  seatIds: number[];
  version: number;
}

export type OpeningCreate = Pick<Opening, 'companyId' | 'departmentId' | 'title' | 'location' | 'ownerEmployeeId' | 'seatCount' | 'targetDate' | 'confidential'> & {
  flowRevisionId?: number;
  requestId: string;
};

export type OpeningChange = Pick<OpeningReassign, 'openingId' | 'expectedVersion' | 'reason' | 'requestId'>;
export type PreviewRequest = Pick<OpeningChange, 'openingId' | 'expectedVersion'> &
  ({ confidential: boolean } | { flowRevisionId: number } | { ownerEmployeeId: number; previousAssignmentId: number });
export interface ChangePreview {
  allowed: boolean;
  blockers: string[];
  ownerEmployeeId: number;
  confidential: boolean;
}

export interface OpeningReassign {
  openingId: number;
  ownerEmployeeId: number;
  previousAssignmentId: number;
  expectedVersion: number;
  reason: string;
  requestId: string;
}
