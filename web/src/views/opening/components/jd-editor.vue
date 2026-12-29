<script setup lang="ts">
  import { ref } from 'vue';
  import type { JdBody } from '/@/types/opening/jd-types';
  import JdContent from './jd-content.vue';

  const body = defineModel<JdBody>({ required: true });
  const preview = ref(false);
  const fields = { responsibilities: '岗位职责', requirements: '任职要求' };
  function append(key: keyof typeof fields, text: string) {
    const original = body.value[key];
    const updated = original + (original ? '\n' : '') + text;
    if (updated.length <= 20000) body.value = { ...body.value, [key]: updated };
  }
</script>

<template>
  <a-space wrap>
    <a-radio-group v-model:value="body.bodyFormat" :aria-label="$ui('正文格式')">
      <a-radio value="MARKDOWN">Markdown</a-radio><a-radio value="PLAIN">{{ $ui('纯文本') }}</a-radio>
    </a-radio-group>
    <a-button @click="preview = !preview">{{ preview ? $ui('返回编辑') : $ui('预览正文') }}</a-button>
  </a-space>
  <p>{{ $ui('切换格式保留原文。Markdown 支持标题、列表和加粗，外部图片及 HTML 只显示源文。') }}</p>
  <JdContent v-if="preview" :body="body" />
  <template v-else>
    <a-form-item v-for="(label, key) in fields" :key="key" :label="label" required>
      <a-space v-if="body.bodyFormat === 'MARKDOWN'" wrap>
        <a-button size="small" @click="append(key, '## 标题')">{{ $ui('追加标题') }}</a-button>
        <a-button size="small" @click="append(key, '- 列表项')">{{ $ui('追加列表项') }}</a-button>
        <a-button size="small" @click="append(key, '**重点**')">{{ $ui('追加加粗') }}</a-button>
      </a-space>
      <a-textarea v-model:value="body[key]" :aria-label="label" :rows="5" show-count :maxlength="20000" />
    </a-form-item>
  </template>
</template>

<style scoped>
  p { margin: 8px 0 16px; font-size: 12px; opacity: .8; }
  .ant-space { margin-bottom: 6px; }
</style>
