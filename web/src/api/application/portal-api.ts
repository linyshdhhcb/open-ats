import { consentChange, type ConsentProfile, type ConsentPurpose } from '/@/utils/portal-consent-utils';

export interface PortalProfile extends ConsentProfile {
  email: string;
  applicationId?: number;
  publicationId?: number;
  offerNotice?: string;
  joining?: { offerId: number; version: number; plannedDate?: string; requestedDate?: string;
    planConfirmed: boolean; materialRevision: number; materialVerified: boolean };
  offer?: { offerId: number; version: number; contentVersion: number; occupationId: number; deadline?: string; issueSeq: number; title: string;
    location: string; amount: number; currency: string; period: string; agreedDate?: string | null; body?: string; items?: { label: string; amount: string }[] };
  supplementRequest?: string;
  activeVersion?: number;
  withdrawal?: string;
  cancelledRounds?: number[];
  options: { arrangementVersion: number; roundNo: number; optionId: number; startsAt: string; endsAt: string; zoneId: string; location: string; selected: boolean }[];
  progress: { label: string; enteredAt: string }[];
}

export const careersBase = import.meta.env.VITE_APP_API_URL || (import.meta.env.DEV ? 'http://127.0.0.1:1024' : '/api');

export async function post<T>(path: string, data: object, session?: string): Promise<T> {
  const headers = new Headers({ 'Content-Type': 'application/json' });
  if (session) headers.set('X-Portal-Session', session);
  const response = await fetch(careersBase + '/portal/' + path, {
    method: 'POST', credentials: 'omit', cache: 'no-store', headers, body: JSON.stringify(data),
  }).catch(() => { throw new Error(path === 'submit'
    ? '未收到提交结果，请原样重试或重新核验查看回执。'
    : '网络发生错误'); });
  if (!response.ok) throw new Error('服务暂不可用，请稍后重试');
  const result = await response.json();
  if (result.code !== 0) throw new Error(result.msg || '请重新核验');
  return result.data;
}

import type { PublicationContent } from '/@/types/opening/publication-types';

export interface Answers {
  name?: string;
  phone?: string;
  EDUCATION?: string;
  EXPERIENCE?: string;
  PORTFOLIO?: string;
  resumeText?: string;
  assetId?: string;
}
import type { FormAnswers, Questionnaire } from '/@/types/application/form-types';

export interface GuestAccess {
  session: string;
  publicationId?: number;
  validUntil: string;
  draftDays: number;
  assetHours: number;
  sessionMinutes: number;
}

export interface IntakeState {
  questionnaire?: Questionnaire;
  formAnswers?: FormAnswers;
  formChanged?: boolean;
  previousForm?: Questionnaire;
  previousAnswers?: FormAnswers;
  revision: number;
  publicationId: number;
  form?: Pick<PublicationContent, 'title' | 'category' | 'requiredFields' | 'resumeOptional'> & { publicationId: number };
  answers?: Answers;
  filename?: string;
  status: 'DRAFT' | 'CLOSED' | 'RECEIVED' | 'REVIEW' | 'UNASSIGNED' | 'ACCEPTED' | 'DUPLICATE';
  receipt?: string;
}

export const portalApi = {
  respond: (session: string, offer: NonNullable<PortalProfile['offer']>, decision: 'ACCEPT' | 'REJECT') =>
    post<PortalProfile>('respond', { offerId: offer.offerId, version: offer.version, contentVersion: offer.contentVersion,
      occupationId: offer.occupationId, issueSeq: offer.issueSeq, decision }, session),
  withdraw: (session: string, version: number) => post<PortalProfile>('withdraw/' + version, {}, session),
  cancelBooking: (session: string, optionId: number, arrangementVersion: number) =>
    post<PortalProfile>('book', { optionId, arrangementVersion, cancel: true }, session),
  book: (session: string, optionId: number, previous?: number, arrangementVersion?: number) => post<PortalProfile>('book', { optionId, previous, arrangementVersion }, session),
  supplement: (session: string, data: { requestId: string; resumeText: string; assetId?: string }) =>
    post<void>('supplement', data, session),
  joining: (session: string, body: Record<string, unknown>) => post<PortalProfile>('joining', body, session),
  intake: (session: string) => post<IntakeState | undefined>('intake', {}, session),
  upload: (session: string, data: { name: string; pdf: string }) => post<{ assetId: string }>('upload', data, session),
  write: (session: string, submit: boolean, data: { revision: number; publicationId: number; confirmVersion: boolean;
    intentConfirmed: boolean; answers: Answers; requestId: string;
    formRevisionId?: number; noticeVersion?: number; formAnswers?: FormAnswers }) => post<IntakeState>(submit ? 'submit' : 'save', data, session),
  draft: (publicationId: number, email: string) => post<string>('draft', { publicationId, email }),
  review: (reference: string) => post<void>('review', { reference }),
  request: (reference: string) => post<void>('request', { reference }),
  verify: (reference: string, proof: string) => post<string>('verify', { reference, proof }),
  profile: (session: string) => post<PortalProfile>('profile', {}, session),
  change: (session: string, email: string) => post<void>('change', { email }, session),
  recover: (ticket: string, proof?: string) => post<string | null>('recover', { ticket, proof }),
  confirm: (session: string, oldProof: string, newProof: string) => post<string>('confirm', { oldProof, newProof }, session),
  consent: (session: string, profile: PortalProfile, purpose: ConsentPurpose) =>
    post<PortalProfile>('consent', consentChange(profile, purpose), session),
  logout: (session: string) => post<void>('logout', {}, session),
};

export async function readPortalPdf(file: File) {
      if (!/\.pdf$/i.test(file.name) || file.size > 10485760) throw new Error('请选择不超过 10 MB 的 PDF');
      const pdf = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result).split(',')[1]);
        reader.onerror = () => reject(new Error('无法读取文件'));
        reader.readAsDataURL(file);
      });
      return pdf;
}

export async function uploadPortalPdf(session: string, file: File) {
  return portalApi.upload(session, { name: file.name, pdf: await readPortalPdf(file) });
}
