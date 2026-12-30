import { postDownload, postRequest } from '/@/api/http-client';

export interface Transfer {
  packageId: string;
  status: string;
  scope: string;
  validUntil: string;
  recipient: string;
  deliveredAt?: string;
}
interface Grant {
  companyId: number;
  assignmentId: number;
}

const prefix = '/recruiting/transfer/';
export const transferApi = {
  list: (key: Grant) => postRequest<Transfer[]>(prefix + 'list', key),
  create: (key: Grant, recipient: string, requestId: string) =>
    postRequest<Transfer>(prefix + 'request', { ...key, recipient, requestId, scope: 'COMPANY_WITH_ORIGINALS' }),
  acknowledge: (key: Grant, row: Transfer, digest: string) => postRequest<boolean>(prefix + 'acknowledge', {
    ...key, packageId: row.packageId, recipient: row.recipient, digest
  }),
  receive: (key: Grant, row: Transfer) => postDownload(prefix + 'download', {
    ...key, packageId: row.packageId, recipient: row.recipient
  }),
};
