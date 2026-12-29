<script setup lang="ts">
import { Select as ASelect } from 'ant-design-vue';
import { useI18n } from 'vue-i18n';
import type { LanguageType } from '/@/types/config';
import { i18nList } from './index';

const { locale } = useI18n();
const emit = defineEmits<{ change: [LanguageType] }>();

function select(value: unknown) {
  const language = i18nList.find(item => item.value === value);
  if (language) {
    locale.value = language.value;
    emit('change', language.value);
  }
}
</script>

<template>
  <ASelect class="language-select" :aria-label="$ui('界面语言')" :value="locale"
    :options="i18nList" :virtual="false" @change="select" />
</template>

<style scoped>
.language-select { min-width: 7rem; }
</style>
