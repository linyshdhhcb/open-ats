import type { App, Ref } from 'vue';
import { watch } from 'vue';
import english from './lang/en-US/ui.json' with { type: 'json' };
import traditional from './lang/zh-TW/ui.json' with { type: 'json' };

let activeLocale: Readonly<Ref<string>> | undefined;
const catalogs: Record<string, Record<string, string>> = { en_US: english, zh_TW: traditional };

/** Look up interface copy only. Applicant records and employer content stay verbatim. */
export function ui(source: string | undefined) {
  if (!source) return source || '';
  const catalog = catalogs[activeLocale?.value || 'zh_CN'];
  return catalog && Object.hasOwn(catalog, source) ? catalog[source] : source;
}

export function installUiLanguage(app: App, locale: Readonly<Ref<string>>) {
  app.config.globalProperties.$ui = ui;
  activeLocale = locale;
  watch(locale, value => {
    document.documentElement.lang = value.replace('_', '-');
    localStorage.setItem('openats_language', value);
  }, { immediate: true });
}
