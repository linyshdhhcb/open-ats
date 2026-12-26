/*
 * 文件类型
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { Enum } from '/@/types/enum';
// 文件上传类型
export const FILE_FOLDER_TYPE_ENUM: Enum<number> = {
  COMMON: {
    value: 1,
    desc: '通用',
  },
};
export default {
  FILE_FOLDER_TYPE_ENUM,
};
