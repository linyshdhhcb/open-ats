<script setup lang="ts">
  import { computed } from 'vue';
  import { brandColor, publicUrl, siteLabels, type Site } from '../../../opening/site-brand';
  const value = defineModel<string>();
  const site = computed<Site>(() => {
    try {
      return JSON.parse(value.value || '{}') || {};
    } catch {
      return {};
    }
  });
  function update(key: keyof Site, input: string) {
    value.value = JSON.stringify({ ...site.value, [key]: input });
  }
</script>

<template>
  <p>{{ $ui('以下资料公开展示。图片可填写站内路径或 HTTPS 链接。留空名称时使用企业名称，确认保存后生效。') }}</p>
  <div class="preview">
    <img v-if="publicUrl(site.hero)" :src="publicUrl(site.hero)" alt="" referrerpolicy="no-referrer" />
    <div>
      <img v-if="publicUrl(site.logo)" :src="publicUrl(site.logo)" alt="Logo" referrerpolicy="no-referrer" />
      {{ site.name }}
      <h2>{{ site.headline }}</h2>
      <p>{{ site.intro }}</p>
      <span :style="{ backgroundColor: brandColor(site.accent) }">{{ $ui('搜索职位') }}</span>
    </div>
  </div>
  <div class="settings">
    <label v-for="(label, key) in siteLabels" :key="key">
      {{ $ui(label) }}
      <a-textarea v-if="key === 'about' || key === 'aboutEn'" :value="site[key]" :maxlength="2000" @update:value="update(key, $event)" />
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
