import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { Opening, OpeningCreate, OpeningReassign, OpeningDetail, OpeningReceipt } from '/@/types/opening/opening-types';

export const openingApi = {
  queryPage: (data: PageQuery & { companyId: number; departmentId?: number; keyword?: string }) =>
    postRequest<Page<Opening>>('/opening/queryPage', data),
  detail: (id: number) => getRequest<OpeningDetail>('/opening/detail/' + id),
  create: (data: OpeningCreate) => postRequest<OpeningReceipt>('/opening/create', data),
  reassign: (data: OpeningReassign) => postRequest<OpeningReceipt>('/opening/reassign', data),
};
