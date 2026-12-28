export interface OfferReceipt {
  offerId: number;
  version: number;
  contentVersion: number;
}

export interface OfferIssue {
  offerId: number;
  expectedVersion: number;
  contentVersion: number;
  ruleVersion: string;
  requestId: string;
}

export interface IssueReceipt extends OfferReceipt {
  occupationId: number;
  issuedAt: string;
}

export interface OfferTerms {
  currency: string;
  period: 'MONTH' | 'YEAR';
  agreedDate?: string | null;
}

export interface OfferCreate extends OfferTerms {
  flowVersion: number;
  visitId: number;

  applicationId: number;
  seatId: number;
  expectedVersion: number;
  requestId: string;
  amount: string;
}

export interface Offer extends OfferReceipt, OfferTerms {
  flowVersion: number;
  visitId: number;
  currentVisit: boolean;
  withdrawalPending?: boolean;
  openingId: number;
  applicationId: number;
  seatId: number;
  seatNo: number;
  title: string;
  departmentId: number;
  departmentName: string;
  location: string;
  amount?: string;
  status: 'DRAFT' | 'ISSUED' | 'ACCEPTED' | 'REJECTED';
  workStatus?: WorkStatus;
  responseId?: number;
  respondedAt?: string;
  handlerAssignmentId?: number;
  handlerEmployeeId?: number;
  onboardingId?: number;
  plannedDate?: string;
  actualDate?: string;
  verifiedAt?: string;
  canRespond: boolean;
  canReassign: boolean;
  canRelease: boolean;
  canConfirmArrival: boolean;
  canIssue: boolean;
  occupationId?: number;
  issuedAt?: string;
  termsChanged: boolean;
  ruleMatched: boolean;
  ruleVersion?: string;
}

export type WorkStatus = 'PENDING_RELEASE' | 'RELEASED' | 'PENDING_ARRIVAL' | 'ARRIVED';

export interface WorkReceipt {
  offerId: number;
  version: number;
  occupationId: number;
}

interface WorkRequest {
  offerId: number;
  expectedVersion: number;
  contentVersion: number;
  occupationId: number;
  requestId: string;
  evidence: string;
}

export interface WorkCommands {
  respondOffline: WorkRequest & { decision: 'ACCEPT' | 'REJECT'; respondedAt: string };
  reassign: WorkRequest & { responseId: number; previousAssignmentId: number; newEmployeeId: number };
  confirmRelease: WorkRequest & { responseId: number; revoked: true };
  confirmArrival: WorkRequest & { onboardingId: number; actualDate: string };
}
export type WorkAction = keyof WorkCommands;
export type WorkCommand = { [K in WorkAction]: { action: K; body: WorkCommands[K] } }[WorkAction];
