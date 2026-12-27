export interface Opening {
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

export interface OpeningSeat {
  seatId: number;
  seatNo: number;
  status: 'OPEN' | 'OCCUPIED' | 'FILLED';
  seatType: 'STANDARD';
  ownerEmployeeId: number;
  openedAt: string;
  targetDate?: string | null;
}

export interface OpeningDetail extends Opening {
  seats: OpeningSeat[];
}

export interface OpeningReceipt {
  openingId: number;
  seatIds: number[];
  version: number;
}

export type OpeningCreate = Pick<Opening, 'companyId' | 'departmentId' | 'title' | 'location' | 'ownerEmployeeId' | 'seatCount' | 'targetDate'> & {
  requestId: string;
};

export interface OpeningReassign {
  openingId: number;
  ownerEmployeeId: number;
  previousAssignmentId: number;
  expectedVersion: number;
  reason: string;
  requestId: string;
}
