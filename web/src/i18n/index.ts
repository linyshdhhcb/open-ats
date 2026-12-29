/*
 * 国际化入口文件
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { LanguageType } from '/@/types/config';
import zh_TW from './lang/zh-TW/index';
import en_US from './lang/en-US/index';
import zh_CN from './lang/zh-CN/index';
import { createI18n } from 'vue-i18n';
import { getInitializedLanguage } from '/@/store/system/app-config-store';

// 语言选择数组
export const i18nList: { label: string; value: LanguageType }[] = [
  {
    label: '简体中文',
    value: 'zh_CN',
  },
  {
    label: '繁體中文',
    value: 'zh_TW',
  },
  {
    label: 'English',
    value: 'en_US',
  },
];

export const messages = {
  zh_TW,
  zh_CN: zh_CN,
  en_US: en_US,
};

const savedLanguage = localStorage.getItem('openats_language') || getInitializedLanguage();
const i18n = createI18n({
  fallbackLocale: 'zh_CN', //预设语言环境
  globalInjection: true,
  legacy: false, //
  locale: Object.hasOwn(messages, savedLanguage) ? savedLanguage as keyof typeof messages : 'zh_CN', //默认初始化的语言
  messages, //
});

export default i18n;
