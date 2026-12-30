import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { ReviewDecision, ReviewOptions, ReviewTask, SubmitReview, OfferConfig, OfferVersion, Offer, OfferCreate, OfferReceipt, OfferIssue, IssueReceipt, WorkCommands, WorkReceipt, WorkStatus } from '/@/types/offer/offer-types';

export const offerApi = {
  reviewOptions: (id: number) => getRequest<ReviewOptions>('/offer/reviewOptions/' + id),
  handoff: (body: Record<string, unknown>) => postRequest<string>('/offer/handoff', body),
  previewHandoff: (body: Record<string, unknown>) =>
    postRequest<{ token: string; accepted: number[]; rejected: number[] }>('/offer/handoff', body),
  joining: (body: Record<string, unknown>) => postRequest<string | number>('/offer/joining', body),
  followup: (body: Record<string, unknown>) => postRequest<number>(body.operation === 'RELEASE' ? '/offer/settle' : '/offer/followup', body),
  submitReview: (body: SubmitReview) => postRequest<{ roundNo: number; taskVersion: number }>('/offer/submitReview', body),
  decide: (body: ReviewDecision) => postRequest<{ decision: string }>('/offer/decide', body),
  reviewDetail: (id: number, round: number, version: number) =>
    getRequest<ReviewTask>('/offer/review/' + id + '/' + round + '/' + version),
  myReviews: (company: number) => getRequest<Pick<ReviewTask, 'offerId' | 'title' | 'contentVersion' | 'roundNo' | 'taskVersion'>[]>('/offer/myReviews/' + company),
  config: (company: number) => getRequest<OfferConfig[]>('/offer/config/' + company),
  publish: (config: OfferConfig) => postRequest<number>('/offer/config', config),
  catalog: (company: number) => getRequest<OfferConfig[]>('/offer/catalog/' + company),
  history: (id: number) => getRequest<OfferVersion[]>('/offer/history/' + id),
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
