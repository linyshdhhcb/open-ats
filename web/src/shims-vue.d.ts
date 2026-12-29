/*
 * 枚举、图标、工具类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { Component } from 'vue';
import type { Composer } from 'vue-i18n';
import type { EnumPlugin } from '/@/types/enum';

declare module '@vue/runtime-core' {
  interface ComponentCustomProperties {
    $ui: typeof import('./i18n/ui')['ui'];
    $t: Composer['t'];
    $enumPlugin: EnumPlugin;
    $lodash: Pick<typeof import('lodash'), 'isEmpty'>;
    $antIcons: Record<string, Component>;
  }
}

declare module 'vue-router' {
  interface RouteMeta {
    title?: string;
    icon?: string;
    componentName?: string;
    keepAlive?: boolean;
    hideInMenu?: boolean;
    parentMenuList?: { name: string; title: string }[];
  }
}
