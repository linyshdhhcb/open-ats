<script setup lang="ts">
  import { ref } from 'vue';
  import { fields, type PublicationContent } from '/@/types/opening/publication-types';

  defineProps<{ job: PublicationContent; lang: number }>();
  const form = ref<HTMLFormElement>();
  const checked = ref(false);
  function validate() {
    checked.value = !!form.value?.reportValidity();
  }
</script>

<template>
  <details>
    <summary>{{ lang ? 'Try the application form' : '试填申请表' }}</summary>
    <form ref="form" autocomplete="off" @input="checked = false" @submit.prevent="validate">
      <label>{{ lang ? 'Name' : '姓名' }}<input required maxlength="80" pattern=".*\S.*" /></label>
      <label>{{ lang ? 'Contact email' : '联系邮箱' }}<input type="email" required maxlength="120" /></label>
      <label v-for="key in job.requiredFields" :key="key">
        {{ fields[key][lang] }}
        <input v-if="key === 'PORTFOLIO'" type="url" required />
        <textarea v-else required rows="2"></textarea>
      </label>
      <label>{{ lang ? 'Resume (PDF)' : '简历（PDF）' }}
        <input type="file" accept="application/pdf" :required="!job.resumeOptional" />
      </label>
      <button type="button" @click="validate">{{ lang ? 'Check required fields' : '检查必填项' }}</button>
      <span v-if="checked" role="status">{{ lang ? 'Valid preview. Nothing submitted.' : '试填通过，内容仅供预览。' }}</span>
    </form>
  </details>
</template>

<style scoped>
  summary { cursor: pointer; color: #155dcc; margin: 16px 0; }
  label { display: grid; gap: 4px; margin-bottom: 12px; }
  input, textarea, button { padding: 6px 10px; border: 1px solid #bbc8d8; border-radius: 6px; max-width: 100%; }
  button { cursor: pointer; margin-right: 12px; }
</style>
