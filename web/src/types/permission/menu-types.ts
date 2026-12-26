/** Fields consumed by the management shell after sign-in. */
export interface MenuEntry {
  menuId: number;
  parentId: number;
  sort: number;
  webPerms?: string;
  apiPerms?: string;
  permsType?: number;
  contextMenuId?: number;
  disabledFlag?: boolean;
  menuName: string;
  menuType: number;
  path?: string;
  component?: string;
  icon?: string;
  visibleFlag?: boolean;
  deletedFlag?: boolean;
  cacheFlag?: boolean;
  frameFlag?: boolean;
  frameUrl?: string;
  children?: MenuEntry[];
}
