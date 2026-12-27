<script setup lang="ts">
  import { computed, onScopeDispose, reactive, shallowRef } from 'vue';
  import ResumeMarkdown from './resume-markdown.vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { ApplicationReceipt, Registration, ResumeSummary } from '/@/types/application/application-types';
  import type { Opening } from '/@/types/opening/opening-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { registrationBody, type ResumeAccess, type ResumeDraft } from '../resume-policy';

  const props = defineProps<{ opening: Opening; previous?: ResumeSummary; access: ResumeAccess }>();
  const emit = defineEmits<{ close: []; denied: []; saved: [result: ApplicationReceipt] }>();
  const user = useUserStore();
  const token = user.token;
  const draft = reactive<ResumeDraft>({
    name: props.previous?.name ?? '', phone: '', email: '', resumeText: '', evidenceRef: '',
    bodyFormat: 'MARKDOWN', precision: 'DATE', intentConfirmed: false,
  });
  const sources = [
    { value: 'REFERRAL', label: '员工推荐' },
    { value: 'EVENT', label: '线下活动' },
    { value: 'UNKNOWN', label: '未知' },
  ];
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const uploading = shallowRef(false);
  const preview = shallowRef(false);
  const pdfName = shallowRef('');
  const extracted = shallowRef('');
  async function upload(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || locked.value || !current()) return;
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
      const { data } = await applicationApi.upload({ openingId: props.opening.openingId, name: file.name, pdf });
      if (!current()) return;
      draft.assetId = data.assetId;
      pdfName.value = file.name;
      extracted.value = data.text;
    } catch {
      if (current()) problem.value = '上传失败，请检查文件和权限，原选择未变更';
    } finally {
      uploading.value = false;
    }
  }
  const retry = shallowRef<Registration>();
  const locked = computed(() => uploading.value || sending.value || !!retry.value);
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function current() {
    return !disposed && user.isCurrentSession(token) && props.access.register && (!props.previous || props.access.reuse);
  }
  async function save() {
    if (!current() || sending.value || uploading.value) return;
    const body = retry.value ?? registrationBody(draft, props.opening.openingId, props.access, props.previous, requestId());
    if (typeof body === 'string') {
      problem.value = body;
      return;
    }
    problem.value = '';
    sending.value = true;
    try {
      const response = await applicationApi.register(body);
      if (current()) emit('saved', response.data);
    } catch (error) {
      if (!current()) return;
      if (error && typeof error === 'object' && 'data' in error && error.data && typeof error.data === 'object' &&
        'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) return emit('denied');
        retry.value = undefined;
        problem.value = '登记失败，请核对本次应聘资料。';
      } else {
        retry.value = body;
        problem.value = '登记结果未知，请按原请求重试。关闭后请先核对记录，以免重复登记。';
      }
    } finally {
      sending.value = false;
    }
  }
</script>

<template>
  <a-modal open :title="previous ? '复用本岗档案' : '手录应聘'" :width="680" :mask-closable="false" :closable="!sending"
    :keyboard="!sending" :confirm-loading="sending || uploading" :cancel-button-props="{ disabled: sending }"
    :ok-text="retry ? '按原请求重试' : '确认登记'" @ok="save" @cancel="emit('close')">
    <p><strong>{{ opening.title }}</strong> · 职位 #{{ opening.openingId }}</p>
    <a-alert v-if="previous" type="info" show-icon class="hint"
      :message="'关联应聘 #' + previous.applicationId + ' 的档案。请核实为同一人，重新填写本次资料，原简历将保留。'" />
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <div class="pair">
        <a-form-item label="候选人姓名" required>
          <a-input v-model:value="draft.name" :maxlength="80" :disabled="locked || !!previous" />
        </a-form-item>
        <a-form-item label="投递来源" required>
          <a-select v-model:value="draft.sourceCode" :options="sources" placeholder="选择本次来源" />
        </a-form-item>
        <a-form-item label="电话（与邮箱至少填一项）">
          <a-input v-model:value="draft.phone" type="tel" autocomplete="off" :maxlength="32" />
        </a-form-item>
        <a-form-item label="邮箱">
          <a-input v-model:value="draft.email" type="email" autocomplete="off" :maxlength="120" />
        </a-form-item>
      </div>
      <a-form-item v-if="access.contact" label="简历原件" extra="PDF，最多 10 MB、100 页。原件和正文至少提供一项。未提交的文件 24 小时后过期。">
        <input v-if="!draft.assetId" type="file" aria-label="上传简历原件" accept="application/pdf,.pdf" :disabled="locked" @change="upload" />
        <span v-if="uploading">正在读取 PDF…</span>
        <template v-if="draft.assetId">
          {{ pdfName }}
          <a-button type="link" @click="draft.assetId = undefined; extracted = ''; pdfName = ''">移除</a-button>
          <details v-if="extracted">
            <summary>校对提取文字</summary>
            <pre style="white-space: pre-wrap; max-height: 180px; overflow: auto">{{ extracted }}</pre>
            <a-button :disabled="!!draft.resumeText || extracted.length > 10000"
              @click="draft.resumeText = extracted; draft.bodyFormat = 'PLAIN'; preview = false">填入空白正文</a-button>
          </details>
        </template>
      </a-form-item>
      <a-form-item label="本次简历正文" :required="!draft.assetId">
        <a-radio-group v-model:value="draft.bodyFormat" @change="preview = false">
          <a-radio value="MARKDOWN">Markdown</a-radio><a-radio value="PLAIN">纯文本</a-radio>
        </a-radio-group>
        <a-button v-if="draft.bodyFormat === 'MARKDOWN'" type="link" @click="preview = !preview">{{ preview ? '编辑' : '预览' }}</a-button>
        <div v-if="!preview && draft.bodyFormat === 'MARKDOWN'">
          <a-button v-for="(value, title) in { 标题: '## 工作经历', 加粗: '**重点**', 列表: '- 项目经历' }" :key="title"
            size="small" @click="draft.resumeText += (draft.resumeText ? '\n' : '') + value">{{ title }}</a-button>
        </div>
        <ResumeMarkdown v-if="preview" :text="draft.resumeText" />
        <a-textarea v-else v-model:value="draft.resumeText" :maxlength="10000" :rows="6" show-count placeholder="工作经历、教育背景和技能" />
      </a-form-item>
      <div class="pair">
        <a-form-item label="投递日期（北京时间）" required>
          <a-date-picker v-model:value="draft.appliedDate" value-format="YYYY-MM-DD" class="full" />
        </a-form-item>
        <a-form-item label="时间精度" required>
          <a-radio-group v-model:value="draft.precision">
            <a-radio value="DATE">仅日期</a-radio>
            <a-radio value="INSTANT">准确时间</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item v-if="draft.precision === 'INSTANT'" label="投递时刻（北京时间）" required>
          <a-time-picker v-model:value="draft.time" value-format="HH:mm:ss" class="full" />
        </a-form-item>
        <a-form-item label="意向凭证编号" required>
          <a-input v-model:value="draft.evidenceRef" :maxlength="120" placeholder="填写凭证编号，无需粘贴原文" />
        </a-form-item>
      </div>
      <a-checkbox v-model:checked="draft.intentConfirmed">已确认候选人本人有意应聘此职位</a-checkbox>
    </a-form>
    <a-alert v-if="problem" type="warning" :message="problem" show-icon class="problem" />
  </a-modal>
</template>

<style scoped lang="less">
  .pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); column-gap: 16px; }
  .hint, :deep(.ant-form-item) { margin-bottom: 14px; }
  .full { width: 100%; }
  .problem { margin-top: 12px; }
  @media (max-width: 580px) { .pair { grid-template-columns: minmax(0, 1fr); } }
</style>
