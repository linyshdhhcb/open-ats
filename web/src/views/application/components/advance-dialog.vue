<script setup lang="ts">
  import { onScopeDispose, shallowRef } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { AdvanceApplication, BoardCard } from '/@/types/application/application-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { advanceBody, canAdvance, type BoardAccess } from '../board-policy';

  const props = defineProps<{ row: BoardCard; access: BoardAccess }>();
  const emit = defineEmits<{ saved: []; denied: []; conflict: []; close: [] }>();
  const user = useUserStore();
  const token = user.token;
  const reason = shallowRef('');
  const sending = shallowRef(false);
  const retry = shallowRef<AdvanceApplication>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function current() {
    return !disposed && user.isCurrentSession(token) && canAdvance(props.access, props.row);
  }
  async function save() {
    if (!current() || sending.value) return;
    const body = retry.value ?? advanceBody(props.access, props.row, reason.value, requestId());
    if (!body) return;
    sending.value = true;
    try {
      const result = (await applicationApi.advance(body)).data;
      if (!current()) return;
      if (result.applicationId === body.applicationId && result.stage === 'INTERVIEW') emit('saved');
      else emit('conflict');
    } catch (error) {
      if (!current()) return;
      if (error && typeof error === 'object' && 'data' in error && error.data && typeof error.data === 'object' &&
          'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) emit('denied');
        else emit('conflict');
      } else {
        retry.value = body;
      }
    } finally {
      sending.value = false;
    }
  }
</script>

<template>
  <a-modal open title="确认推进到面试" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-text="retry ? '按原请求重试' : '确认推进'"
    @cancel="emit('close')" @ok="save">
    <p><strong>{{ row.name }}</strong> · 职位 #{{ row.openingId }} · 应聘 #{{ row.applicationId }}</p>
    <p>确认结束初筛并进入面试阶段？此操作不会自动安排面试。</p>
    <a-textarea v-model:value="reason" aria-label="推进原因" :rows="3" :maxlength="200" show-count
      placeholder="推进原因（选填），请勿填写联系方式等敏感信息" :disabled="sending || !!retry" />
    <a-alert v-if="retry" type="warning" show-icon message="结果未知，请按原请求重试。关闭后请先刷新核对阶段。" />
  </a-modal>
</template>

<style scoped lang="less">
  strong { overflow-wrap: anywhere; }
  .ant-alert { margin-top: 20px; }
</style>
