import { postRequest } from '/@/api/http-client';
import type { Site } from '/@/views/opening/site-brand';

export const brandApi = {
  read: (companyId: number) => postRequest<{ digest: string; site: Site }>('/application/brand/read', { companyId }),
  publish: (companyId: number, requestId: string, digest: string, site: Site) =>
    postRequest<string>('/application/brand/publish', { companyId, requestId, digest, site }),
};
