import { postRequest } from '/@/api/http-client';

export interface TalentCard {
  id: number; name: string; mine: boolean; favorite: boolean; category?: string; tags: string[]; untilAt?: string;
}
export interface TalentDetail {
  card: TalentCard; department?: number; text?: string; email?: string; source?: string; appliedDate?: string; download: boolean;
  shares: { employee: number; name: string; untilAt: string; downloadable: boolean }[];
  history: { id: number; title: string; status: string; untilAt: string; verifiedAt?: string; evidence?: string; result?: number }[];
}
const root = '/application/talent/';
export const talentApi = {
  list: (company: number) => postRequest<TalentCard[]>(root + 'list', { company }),
  detail: (id: number) => postRequest<TalentDetail>(root + 'detail', { id }),
  download: (id: number) => postRequest<string>(root + 'download', { id }),
  labels: (action: 'classify' | 'add', id: number, category: string, tags: string[]) =>
    postRequest<void>(root + action, { id, category, tags }),
  favorite: (id: number, value: boolean) => postRequest<void>(root + 'favorite', { id, value }),
  share: (id: number, employee: number, until: string, download: boolean) =>
    postRequest<void>(root + 'share', { id, employee, until, download }),
  unshare: (id: number, employee: number) => postRequest<void>(root + 'unshare', { id, employee }),
  invite: (id: number, opening: number, until: string) => postRequest<void>(root + 'invite', { id, opening, until }),
  verify: (id: number, invite: number, accepted: boolean, evidence: string) =>
    postRequest<void>(root + 'verify', { id, invite, accepted, evidence }),
  convert: (id: number, invite: number) => postRequest<number>(root + 'convert', { id, invite }),
};
