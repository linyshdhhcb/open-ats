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
  applicationId: number;
  seatId: number;
  expectedVersion: number;
  requestId: string;
  amount: string;
}

export interface Offer extends OfferReceipt, OfferTerms {
  openingId: number;
  applicationId: number;
  seatId: number;
  seatNo: number;
  title: string;
  departmentName: string;
  location: string;
  amount?: string;
  status: 'DRAFT' | 'ISSUED';
  canIssue: boolean;
  occupationId?: number;
  issuedAt?: string;
  termsChanged: boolean;
  ruleMatched: boolean;
  ruleVersion?: string;
}
