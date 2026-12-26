export interface TableColumn {
  title: string;
  dataIndex: string;
  width?: number;
  columnKey?: string;
  showFlag?: boolean;
  sort?: number;
  dragAndDropFlag?: boolean;
  fixed?: string | boolean;
  ellipsis?: boolean;
  align?: string;
  key?: string;
}
export interface SavedColumn {
  columnKey: string;
  width?: number | null;
  showFlag: boolean;
  sort: number;
}
