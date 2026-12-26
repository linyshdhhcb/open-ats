import type { PageQuery, TimeFilter } from '../api-types';

export interface AuditQuery extends PageQuery, TimeFilter {
  keywords?: string;
  requestKeywords?: string;
  userName?: string;
  successFlag?: number | boolean;
}

export interface AuditLog {
  operateLogId: number;
  operateUserId: number;
  operateUserType: number;
  operateUserName: string;
  module: string;
  content: string;
  url: string;
  method: string;
  param: string;
  response: string;
  ip: string;
  ipRegion: string;
  userAgent: string;
  successFlag: boolean;
  failReason: string;
  updateTime: string;
  createTime: string;
}
