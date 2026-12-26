/*
 * 所有常量入口
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import menu from '/@/constants/permission/menu-constants';
import { LOGIN_DEVICE_ENUM } from '/@/constants/auth/login-device-enums';
import { FLAG_NUMBER_ENUM, GENDER_ENUM, USER_TYPE_ENUM } from './common-constants';
import { LAYOUT_ENUM } from './layout-enums';
import file from '/@/constants/file/file-enums';
import loginLog from '/@/constants/auth/login-log-enums';
import message from '/@/constants/notification/message-enums';

export default {
  FLAG_NUMBER_ENUM,
  LOGIN_DEVICE_ENUM,
  GENDER_ENUM,
  USER_TYPE_ENUM,
  LAYOUT_ENUM,
  ...loginLog,
  ...menu,
  ...file,
  ...message,
};
