/*
 * localStorage 相关操作
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

export const localSave = (key: string, value: string) => {
  localStorage.setItem(key, value);
};

export const localRead = (key: string) => {
  return localStorage.getItem(key) || '';
};

export const localRemove = (key: string) => {
  localStorage.removeItem(key);
};
