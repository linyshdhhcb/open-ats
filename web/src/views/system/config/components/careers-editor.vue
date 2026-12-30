<script setup lang="ts">
  import { computed, ref } from 'vue';
  import { brandColor, publicUrl, siteLabels, displayText, type Site } from '../../../opening/site-brand';
  const site = defineModel<Site>({ required: true });
  const locale = ref('zh_CN');
  const mobile = ref(false);
  const keys = Object.keys(siteLabels) as (keyof Site)[];
  const labels = computed(() => keys.filter(key => {
    if (key.endsWith('En')) return locale.value === 'en_US';
    if (key.endsWith('Tw')) return locale.value === 'zh_TW';
    return locale.value === 'zh_CN' || !(key + 'En' in siteLabels);
  }));
  // Do not fetch a remote origin before the server has validated the proposed publication.
  function localImage(value?: string) {
    const url = publicUrl(value);
    if (!url) return;
    const item = new URL(url);
    if (item.origin === location.origin && /^\/(careers|brand)\/[a-z0-9/_-]+\.(png|jpe?g|webp)$/i.test(item.pathname)) return url;
  }
  function update(key: keyof Site, input: string) {
    site.value = { ...site.value, [key]: input };
  }
</script>
<template>
  <p>{{ $ui('图片使用站内品牌目录或受信来源的 PNG、JPEG、WebP。缺译文时显示默认文案。') }}</p>
  <a-tabs v-model:active-key="locale">
    <a-tab-pane key="zh_CN" tab="简体中文" /><a-tab-pane key="zh_TW" tab="繁體中文" /><a-tab-pane key="en_US" tab="English" />
    <template #rightExtra><a-switch v-model:checked="mobile" :checked-children="$ui('手机')" :un-checked-children="$ui('桌面')" /></template>
  </a-tabs>
  <div class="preview" :style="{maxWidth: mobile ? '375px' : '100%', margin: 'auto'}">
    <img v-if="localImage(site.hero)" :src="localImage(site.hero)" alt="" referrerpolicy="no-referrer" />
    <div>
      <img :src="localImage(site.logo) || '/brand/openats.svg'" alt="" referrerpolicy="no-referrer" />
      {{ displayText(site,'name',locale) || 'OpenATS' }}
      <h2>{{ displayText(site,'headline',locale) }}</h2>
      <p>{{ displayText(site,'intro',locale) }}</p>
      <span :style="{ backgroundColor: brandColor(site.accent) }">{{ $ui('搜索职位') }}</span>
    </div>
  </div>
  <div class="settings">
    <label v-for="key in labels" :key="key">
      {{ $ui(siteLabels[key]) }}
      <a-textarea v-if="key.startsWith('about')" :value="site[key]" :maxlength="2000" @update:value="update(key, $event)" />
      <a-input v-else :value="site[key]" :maxlength="512" @update:value="update(key, $event)" />
    </label>
  </div>
</template>

<style scoped>
  .settings {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(210px, 100%), 1fr));
    gap: 12px;
    padding: 14px 0;
  }
  .preview {
    position: relative;
    background: #102849;
    color: white;
    overflow: hidden;
    border-radius: 12px;
  }
  .preview > img {
    position: absolute;
    width: 100%;
    height: 100%;
    object-fit: cover;
    opacity: 0.65;
  }
  .preview div {
    position: relative;
    background: linear-gradient(90deg, #071929bc, transparent);
    padding: 24px;
    overflow-wrap: anywhere;
  }
  .preview div img {
    height: 28px;
    max-width: 80px;
  }
  .preview h2 {
    color: white;
  }
  .preview span {
    padding: 5px 14px;
    border-radius: 20px;
  }
</style>
