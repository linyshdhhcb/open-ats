import type { CloseKey, ClosePreview, CloseBody, ReopenBody, DispositionBody, Disposition, DispositionStatus, LifecycleReceipt, WorkKind }
  from '/@/types/opening/lifecycle-types';
import type { JdTemplate, TemplateQuery, TemplateWrite, RevisionWrite } from '/@/types/opening/jd-types';
import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { SeatChange, FullNoticeChange, CapacityReceipt, Opening, OpeningChange, PreviewRequest, ChangePreview, IntakeStatus, OpeningCreate, OpeningReassign, OpeningDetail, OpeningReceipt } from '/@/types/opening/opening-types';

import type { Publication, PublicationContent } from '/@/types/opening/publication-types';

export const openingApi = {
  publication: (id: number) => getRequest<Publication | null>('/opening/publication/' + id),
  publish: (body: { openingId: number; expectedVersion: number; startsAt: string; endsAt: string; content: PublicationContent }) =>
    postRequest<number>('/opening/publish', body),
  withdrawPublication: (id: number, version: number) => postRequest<void>('/opening/withdrawPublication/' + id + '/' + version),
  closePreview: (data: CloseKey) => postRequest<ClosePreview>('/opening/closePreview', data),
  close: (data: CloseBody) => postRequest<LifecycleReceipt>('/opening/close', data),
  reopen: (data: ReopenBody) => postRequest<LifecycleReceipt>('/opening/reopen', data),
  dispositionPage: (data: PageQuery & { openingId: number; status?: DispositionStatus; objectType?: WorkKind; periodId?: number }) =>
    postRequest<Page<Disposition>>('/opening/dispositionPage', data),
  resolveDisposition: (data: DispositionBody) => postRequest<LifecycleReceipt>('/opening/resolveDisposition', data),
  reassignDisposition: (data: DispositionBody) => postRequest<LifecycleReceipt>('/opening/reassignDisposition', data),
  freezeSeat: (data: SeatChange) => postRequest<CapacityReceipt>('/opening/freezeSeat', data),
  unfreezeSeat: (data: SeatChange) => postRequest<CapacityReceipt>('/opening/unfreezeSeat', data),
  ackFullNotice: (data: FullNoticeChange) => postRequest<CapacityReceipt>('/opening/ackFullNotice', data),
  bindFlow: (data: { openingId: number; expectedVersion: number; flowRevisionId: number; requestId: string }) =>
    postRequest<OpeningReceipt>('/opening/bindFlow', data),
  templatePage: (data: TemplateQuery) => postRequest<Page<JdTemplate>>('/opening/templatePage', data),
  saveTemplate: (data: TemplateWrite) =>
    postRequest<{ templateId: number; revisionNo: number }>('/opening/saveTemplate', data),
  reviseJD: (data: RevisionWrite) =>
    postRequest<{ openingId: number; version: number; revisionNo: number }>('/opening/reviseJD', data),
  queryPage: (data: PageQuery & { companyId: number; departmentId?: number; keyword?: string; confidential?: boolean; intakeStatus?: IntakeStatus; ownerEmployeeId?: number }) =>
    postRequest<Page<Opening>>('/opening/queryPage', data),
  detail: (id: number) => getRequest<OpeningDetail>('/opening/detail/' + id),
  create: (data: OpeningCreate) => postRequest<OpeningReceipt>('/opening/create', data),
  changePreview: (data: PreviewRequest) => postRequest<ChangePreview>('/opening/changePreview', data),
  setConfidentiality: (data: OpeningChange & { confidential: boolean }) => postRequest<OpeningReceipt>('/opening/setConfidentiality', data),
  stopIntake: (data: OpeningChange) => postRequest<OpeningReceipt>('/opening/stopIntake', data),
  resumeIntake: (data: OpeningChange) => postRequest<OpeningReceipt>('/opening/resumeIntake', data),
  reassign: (data: OpeningReassign) => postRequest<OpeningReceipt>('/opening/reassign', data),
};
