import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { Offer, OfferCreate, OfferReceipt, OfferIssue, IssueReceipt } from '/@/types/offer/offer-types';

export const offerApi = {
  queryPage: (data: PageQuery & { companyId: number; openingId?: number }) =>
    postRequest<Page<Offer>>('/offer/queryPage', data),
  detail: (id: number) => getRequest<Offer>('/offer/detail/' + id),
  issue: (data: OfferIssue) => postRequest<IssueReceipt>('/offer/issue', data),
  create: (data: OfferCreate) => postRequest<OfferReceipt>('/offer/create', data),
};
