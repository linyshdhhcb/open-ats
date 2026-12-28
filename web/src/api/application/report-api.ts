import { postRequest } from '/@/api/http-client';

interface Job { id: number; company: number; department: number; title: string; detail: boolean }
interface Option { id: number; name: string }
export interface Query { company: number; department?: number; openings: number[]; start: string; end: string }
export interface Summary {
  people: number; applications: number; interviews: number; interviewRate?: number; accepted: number;
  referred: number; disputed: number; referralAccepted: number; referralArrived: number;
  fills: number; arrivals: number; averageAcceptDays?: number;
  stages: { metric: string; applications: number; visits: number; seconds: number; net: number; ongoing: number }[];
  workload: { opening: number; employee: number; name: string; handled: number; pending: number }[];
}
interface Version { id: number; cutoff: string; rule: number; result: Summary }
interface Report { cutoff: string; rule: number; result: Summary; history: Version[]; detail: boolean }
interface Detail {
  lines: { id: number; opening: number; applied: string; stage: string; source: string; referral: string;
    accepted?: string; terminal?: string; days?: number; visits: { metric: string; seconds: number; net: number; ongoing: boolean }[] }[];
  fills: { application: number; opening: number; seat: number; opened: string; accepted: string; days?: number;
    arrived?: string; verified?: string; released?: string }[];
}
const root = '/application/report/';
export const reportApi = {
  filters: () => postRequest<{ jobs: Job[]; companies: Option[]; departments: Option[] }>(root + 'filters'),
  query: (q: Query) => postRequest<Report>(root + 'query', q),
  publish: (q: Query) => postRequest<Report>(root + 'publish', q),
  detail: (q: Query) => postRequest<Detail>(root + 'detail', q),
};
