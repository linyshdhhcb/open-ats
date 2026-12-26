/*
 * 项目的配置信息
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { defineStore } from 'pinia';
import { appDefaultConfig } from '/@/config/app-config';
import localStorageKeyConst from '/@/constants/storage-key-constants';
import { errorReporter } from '/@/utils/error-reporting-utils';
import { AppConfig } from '/@/types/config';
import { localRead } from '/@/utils/local-storage-utils';

let state = {
  ...appDefaultConfig,
};

let appConfigStr = localRead(localStorageKeyConst.APP_CONFIG);
let language = appDefaultConfig.language;
if (appConfigStr) {
  try {
    state = { ...appDefaultConfig, ...JSON.parse(appConfigStr) };
    language = state.language;
  } catch (e) {
    errorReporter.captureError(e);
  }
}

/**
 * 获取初始化的语言
 */
export const getInitializedLanguage = function () {
  return language;
};

export const useAppConfigStore = defineStore({
  id: 'appConfig',
  state: (): AppConfig => ({
    // 读取config下的默认配置
    ...state,
    // 全屏
    fullScreenFlag: false,
  }),
  actions: {
    reset() {
      this.$patch(appDefaultConfig);
    },
    startFullScreen() {
      this.fullScreenFlag = true;
    },
    exitFullScreen() {
      this.fullScreenFlag = false;
    },
  },
});
