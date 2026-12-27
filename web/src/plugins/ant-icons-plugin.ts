import { defineAsyncComponent, type App, type Component } from 'vue';
import * as commonIcons from './ant-icon-common-plugin';

type Catalog = typeof import('@ant-design/icons-vue');
type IconName = Extract<keyof Catalog, `${string}Outlined` | `${string}Filled` | `${string}TwoTone`>;

declare const __ANT_ICON_NAMES__: readonly IconName[];
export const iconNames = __ANT_ICON_NAMES__;
const immediate: Partial<Record<IconName, Component>> = commonIcons;

export function installAntIcons(app: App) {
  const icons: Record<string, Component> = Object.create(null);
  for (const name of iconNames) {
    const component = immediate[name] ?? defineAsyncComponent(async () => {
      const catalog = await import('@ant-design/icons-vue');
      return catalog[name];
    });
    icons[name] = component;
    app.component(name, component);
  }
  app.config.globalProperties.$antIcons = icons;
}
