export const siteLabels = {
  name: '公司名称',
  nameTw: '繁中名称',
  nameEn: '英文名称',
  logo: 'Logo 图片路径',
  hero: '首页主图路径',
  headline: '首页标题',
  headlineTw: '繁中标题',
  headlineEn: '英文标题',
  intro: '副标题',
  introTw: '繁中副标题',
  introEn: '英文副标题',
  about: '公司介绍',
  aboutTw: '繁中介绍',
  aboutEn: '英文介绍',
  website: '企业官网',
  contact: '招聘联系邮箱',
  privacy: '隐私政策链接',
  registration: '备案信息',
  footer: '页脚文字',
  footerTw: '繁中页脚',
  footerEn: '英文页脚',
  accent: '品牌色（#RRGGBB）',
};
export type Site = Partial<Record<keyof typeof siteLabels, string>>;

export function publicUrl(value?: string) {
  if (!value || value.startsWith('//') || value.includes('\\') || value.includes('%') ||
      (!value.startsWith('/') && !value.startsWith('https://'))) return;
  try {
    const url = new URL(value, location.origin);
    if (url.username || url.password || /^\/(?:api|portal)(\/|$)/i.test(url.pathname)) return;
    if (url.protocol === 'https:' || url.origin === location.origin) return url.href;
  } catch {
    return;
  }
}

export function brandColor(value?: string) {
  return value && /^#[0-9a-f]{6}$/i.test(value) ? value : '#1559db';
}

export type DisplayField = 'name' | 'headline' | 'intro' | 'about' | 'footer';

export function displayText(site: Site, field: DisplayField, locale: string) {
  const suffix = locale === 'zh_TW' ? 'Tw' : locale === 'en_US' ? 'En' : '';
  return site[(field + suffix) as keyof Site]?.trim() || site[field]?.trim() || '';
}
