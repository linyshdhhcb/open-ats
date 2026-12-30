import type { Component } from 'vue';

export type ViewModule = { default: Component & { name?: string } };
const views = import.meta.glob<ViewModule>('../views/**/*.vue');

/** The same exact component key is required in the editor and in the menu returned at sign-in. */
export function menuView(component?: string) {
  if (!component || !component.startsWith('/')) return;
  const key = '../views' + component;
  return Object.hasOwn(views, key) ? views[key] : undefined;
}
