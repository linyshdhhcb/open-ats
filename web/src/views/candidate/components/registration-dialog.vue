<script setup lang="ts">
  import { computed, onScopeDispose, reactive, shallowRef } from 'vue';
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
    precision: 'DATE', intentConfirmed: false,
  });
  const sources = [
    { value: 'REFERRAL', label: '员工推荐' },
    { value: 'EVENT', label: '线下活动' },
    { value: 'UNKNOWN', label: '未知' },
  ];
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const retry = shallowRef<Registration>();
  const locked = computed(() => sending.value || !!retry.value);
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function current() {
    return !disposed && user.isCurrentSession(token) && props.access.register && (!props.previous || props.access.reuse);
  }
  async function save() {
    if (!current() || sending.value) return;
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
    :keyboard="!sending" :confirm-loading="sending" :cancel-button-props="{ disabled: sending }"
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
          <a-input v-model:value="draft.phone" :maxlength="32" />
        </a-form-item>
        <a-form-item label="邮箱">
          <a-input v-model:value="draft.email" :maxlength="120" />
        </a-form-item>
      </div>
      <a-form-item label="本次简历正文" required>
        <a-textarea v-model:value="draft.resumeText" :maxlength="10000" :rows="4" show-count placeholder="填写与本职位有关的工作经历、教育背景和技能" />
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
