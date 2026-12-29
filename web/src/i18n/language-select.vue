<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { i18nList } from './index';
const { locale } = useI18n();
const emit = defineEmits<{ change: [string] }>();
function select(event: Event) {
  const value = (event.target as HTMLSelectElement).value;
  locale.value = value;
  emit('change', value);
}
</script>
<template>
  <select class="language-select" :aria-label="$ui('界面语言')" :value="locale" @change="select">
    <option v-for="item in i18nList" :key="item.value" :value="item.value">{{ item.text }}</option>
  </select>
</template>
<style scoped>
.language-select { min-height: 36px; padding: 4px 8px; border: 1px solid #cbd5e1; border-radius: 8px; background: white; color: #24364a; font: 14px/1.4 system-ui, sans-serif; }
</style>
