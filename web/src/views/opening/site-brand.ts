export const siteLabels = {
  name: '公司名称',
  nameEn: '英文名称',
  logo: 'Logo 图片路径',
  hero: '首页主图路径',
  headline: '首页标题',
  headlineEn: '英文标题',
  intro: '副标题',
  introEn: '英文副标题',
  about: '公司介绍',
  aboutEn: '英文介绍',
  website: '企业官网',
  contact: '招聘联系邮箱',
  privacy: '隐私政策链接',
  registration: '备案信息',
  footer: '页脚文字',
  footerEn: '英文页脚',
  accent: '品牌色（#RRGGBB）',
};
export type Site = Partial<Record<keyof typeof siteLabels, string>>;

export function publicUrl(value?: string) {
  if (!value) return;
  try {
    const url = new URL(value, location.origin);
    if (url.username || url.password || url.pathname.startsWith('/api/')) return;
    if (url.protocol === 'https:' || url.origin === location.origin) return url.href;
  } catch {
    return;
  }
}

export function brandColor(value?: string) {
  return value && /^#[0-9a-f]{6}$/i.test(value) ? value : '#1559db';
}
