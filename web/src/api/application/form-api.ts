import { postRequest } from '/@/api/http-client';
import type { FormKind, FormCode, Definition, Revision } from '/@/types/application/form-types';

interface Catalog { companyId: number; kind: FormKind; code: FormCode }
type Receipt = Pick<Revision, 'formRevisionId' | 'revision' | 'version'>;
export const formApi = {
  history: (data: Catalog & { before?: number }) => postRequest<Revision[]>('/application/forms/history', data),
  save: (data: Catalog & { expectedRevision: number; sourceRevisionId?: number; requestId: string; definition: Definition }) =>
    postRequest<Receipt>('/application/forms/save', data),
  publish: (data: { companyId: number; formRevisionId: number; expectedVersion: number; requestId: string }) =>
    postRequest<Receipt>('/application/forms/publish', data),
};
