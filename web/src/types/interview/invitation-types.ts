export type InvitationState = 'READY' | 'EXCLUDED' | 'QUEUED' | 'CLAIMED' | 'SENDING' |
  'BOUNCED' | 'ACCEPTED' | 'DELIVERED' | 'FAILED' | 'UNKNOWN' | 'INVALID';
export type Exclusion = 'UNAVAILABLE' | 'CHANGED' | 'NOT_BOOKABLE' | 'NO_CONTACT';
export interface InvitationRow {
  interviewId?: number;
  roundNo?: number;
  recipient?: string;
  snapshot?: string;
  itemId?: number;
  attempt?: number;
  status: InvitationState;
  exclusion?: Exclusion;
  duplicate: boolean;
  canRetry: boolean;
}

export interface InvitationPreview {
  templateVersion: string;
  items: InvitationRow[];
}

export interface InvitationBatch extends InvitationPreview {
  companyId: number;
  batchId: number;
  createdAt: string;
}

export interface InvitationSubmit {
  companyId: number;
  requestId: string;
  templateVersion: string;
  items: { interviewId: number; snapshot?: string }[];
}
