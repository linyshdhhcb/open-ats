import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { Offer, OfferCreate, OfferReceipt, OfferIssue, IssueReceipt, WorkCommands, WorkReceipt, WorkStatus } from '/@/types/offer/offer-types';

export const offerApi = {
  queryPage: (data: PageQuery & { companyId: number; openingId?: number; workStatus?: WorkStatus }) =>
    postRequest<Page<Offer>>('/offer/queryPage', data),
  detail: (id: number) => getRequest<Offer>('/offer/detail/' + id),
  respondOffline: (data: WorkCommands['respondOffline']) => postRequest<WorkReceipt>('/offer/respondOffline', data),
  reassign: (data: WorkCommands['reassign']) => postRequest<WorkReceipt>('/offer/reassign', data),
  confirmRelease: (data: WorkCommands['confirmRelease']) => postRequest<WorkReceipt>('/offer/confirmRelease', data),
  confirmArrival: (data: WorkCommands['confirmArrival']) => postRequest<WorkReceipt>('/offer/confirmArrival', data),
  issue: (data: OfferIssue) => postRequest<IssueReceipt>('/offer/issue', data),
  create: (data: OfferCreate) => postRequest<OfferReceipt>('/offer/create', data),
};
