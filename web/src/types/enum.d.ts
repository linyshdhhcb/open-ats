/*
 * @Author: zhuoda
 * @Date: 2021-08-18 16:58:28
 * @LastEditTime: 2021-08-26
 * @LastEditors: zhuoda
 * @Description:
 */
export interface EnumWrapper<T> {
  [key: string]: Enum<T>;
}

export interface Enum<T> {
  [key: string]: EnumItem<T>;
}

export interface EnumItem<T = string | number> {
  value: T;
  desc: string;
}

export interface EnumPlugin {
  getDescByValue(constantName: string, value: unknown): string;

  getValueDescList(constantName: string): EnumItem[];
}
