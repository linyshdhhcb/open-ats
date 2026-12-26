/*
 * 枚举插件
 * 此插件为 1024创新实验室 自创的插件
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { App } from 'vue';
import { FLAG_NUMBER_ENUM } from '/@/constants/common-constants';
import type { EnumWrapper, EnumItem, EnumPlugin } from '/@/types/enum';

export default {
  install(app: App, enumRegistry: EnumWrapper<string | number>) {
    function getValueDescList(name: string): EnumItem[] {
      if (!Object.prototype.hasOwnProperty.call(enumRegistry, name)) {
        console.error('未注册枚举 ' + name + '，请检查 constants/index.ts');
        return [];
      }
      return Object.values(enumRegistry[name]);
    }

    const enumPlugin: EnumPlugin = {
      getValueDescList,
      getDescByValue(name, value) {
        if (name === 'FLAG_NUMBER_ENUM' && typeof value === 'boolean') {
          value = value ? FLAG_NUMBER_ENUM.TRUE.value : FLAG_NUMBER_ENUM.FALSE.value;
        }
        return getValueDescList(name).find((item) => item.value === value)?.desc ?? '';
      },
    };

    app.config.globalProperties.$enumPlugin = enumPlugin;
    app.provide('enumPlugin', enumPlugin);
  },
};
