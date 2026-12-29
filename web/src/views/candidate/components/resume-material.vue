<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { onScopeDispose, shallowRef } from 'vue';
  import ResumeMarkdown from './resume-markdown.vue';
  import { applicationApi } from '/@/api/application/application-api';
  import type { ResumeDraft } from '../resume-policy';

  const props = defineProps<{ openingId: number; previous?: boolean; contact: boolean; locked: boolean; current: () => boolean }>();
  const draft = defineModel<ResumeDraft>('draft', { required: true });
  const uploading = defineModel<boolean>('uploading', { required: true });
  const problem = defineModel<string>('problem', { required: true });
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  const current = () => !disposed && props.contact && props.current();
  const sources = [
    { value: 'REFERRAL', get label() { return ui('员工推荐'); } },
    { value: 'EVENT', get label() { return ui('线下活动'); } },
    { value: 'UNKNOWN', get label() { return ui('未知'); } },
  ];
  const preview = shallowRef(false);
  const pdfName = shallowRef('');
  const extracted = shallowRef('');
  async function upload(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || props.locked || !current()) return;
    problem.value = '';
    if (!/\.pdf$/i.test(file.name) || !file.size || file.size > 10485760) {
      problem.value = '仅支持非空且不超过 10 MB 的 PDF';
      return;
    }
    uploading.value = true;
    try {
      const pdf = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result).split(',')[1]);
        reader.onerror = reject;
        reader.readAsDataURL(file);
      });
      if (!current()) return;
      const { data } = await applicationApi.upload({ openingId: props.openingId, name: file.name, pdf });
      if (!current()) return;
      draft.value.assetId = data.assetId;
      pdfName.value = file.name;
      extracted.value = data.text;
    } catch {
      if (current()) problem.value = '上传失败，请检查文件和权限，原选择未变更';
    } finally {
      uploading.value = false;
    }
  }
</script>

<template>
  <div class="pair">
    <a-form-item :label="$ui('候选人姓名')" required>
      <a-input :aria-label="$ui('候选人姓名')" :aria-invalid="problem.includes('姓名')" v-model:value="draft.name" :maxlength="80" :disabled="locked || !!previous" />
    </a-form-item>
    <a-form-item :label="$ui('投递来源')" required>
      <a-select :aria-label="$ui('投递来源')" v-model:value="draft.sourceCode" :options="sources" :placeholder="$ui('选择本次来源')" />
    </a-form-item>
    <a-form-item :label="$ui('电话（与邮箱至少填一项）')">
      <a-input :aria-label="$ui('电话')" :aria-invalid="problem.includes('电话') || problem.includes('手机号') || (problem.includes('联系方式') && draft.phone.length > 32)" v-model:value="draft.phone" type="tel" autocomplete="off" :maxlength="32" />
    </a-form-item>
    <a-form-item :label="$ui('邮箱')">
      <a-input :aria-label="$ui('邮箱')" :aria-invalid="problem.includes('联系方式') && draft.phone.length <= 32" v-model:value="draft.email" type="email" autocomplete="off" :maxlength="120" />
    </a-form-item>
  </div>
  <a-form-item v-if="contact" :label="$ui('简历原件')" :extra="$ui('PDF，最多 10 MB、100 页。原件和正文至少提供一项。未提交的文件 24 小时后过期。')">
    <input v-if="!draft.assetId" type="file" :aria-label="$ui('上传简历原件')" accept="application/pdf,.pdf" :disabled="locked" @change="upload" />
    <span v-if="uploading">{{ $ui('正在读取 PDF…') }}</span>
    <template v-if="draft.assetId">
      {{ pdfName }}
      <a-button type="link" @click="draft.assetId = undefined; extracted = ''; pdfName = ''">{{ $ui('移除') }}</a-button>
      <details v-if="extracted">
        <summary>{{ $ui('校对提取文字') }}</summary>
        <pre style="white-space: pre-wrap; max-height: 180px; overflow: auto">{{ extracted }}</pre>
        <a-button :disabled="!!draft.resumeText || extracted.length > 10000"
          @click="draft.resumeText = extracted; draft.bodyFormat = 'PLAIN'; preview = false">{{ $ui('填入空白正文') }}</a-button>
      </details>
    </template>
  </a-form-item>
  <a-form-item :label="$ui('本次简历正文')" :required="!draft.assetId">
    <a-radio-group v-model:value="draft.bodyFormat" @change="preview = false">
      <a-radio value="MARKDOWN">Markdown</a-radio><a-radio value="PLAIN">{{ $ui('纯文本') }}</a-radio>
    </a-radio-group>
    <a-button v-if="draft.bodyFormat === 'MARKDOWN'" type="link" @click="preview = !preview">{{ preview ? $ui('编辑') : $ui('预览') }}</a-button>
    <div v-if="!preview && draft.bodyFormat === 'MARKDOWN'">
      <a-button v-for="(value, title) in { 标题: '## 工作经历', 加粗: '**重点**', 列表: '- 项目经历' }" :key="title"
        size="small" @click="draft.resumeText += (draft.resumeText ? '\n' : '') + value">{{ title }}</a-button>
    </div>
    <ResumeMarkdown v-if="preview" :text="draft.resumeText" />
    <a-textarea v-else :aria-label="$ui('简历正文')" :aria-invalid="problem.includes('简历正文')" v-model:value="draft.resumeText" :maxlength="10000" :rows="6" show-count :placeholder="$ui('工作经历、教育背景和技能')" />
  </a-form-item>
</template>

<style scoped>
  .pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); column-gap: 16px; }
  @media (max-width: 580px) { .pair { grid-template-columns: minmax(0, 1fr); } }
</style>
