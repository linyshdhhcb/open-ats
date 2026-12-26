export interface ApiResponse<T> {
  code: number;
  msg: string;
  ok: boolean;
  data: T;
  dataType: number;
}

export interface PageQuery {
  pageNum: number;
  pageSize: number;
  searchCount?: boolean;
  sortItemList?: { column: string; isAsc: boolean }[];
}

export interface Page<T> {
  list: T[];
  total: number;
  pageNum: number;
  pageSize: number;
  pages: number;
  emptyFlag: boolean;
}

export interface TimeFilter {
  startDate?: string;
  endDate?: string;
}

export type Draft<T> = { [K in keyof T]?: T[K] | null };

export interface ClientInfo {
  browser?: string;
  os?: string;
  device?: string;
}
