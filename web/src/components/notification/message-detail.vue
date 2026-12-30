<script setup lang="ts">
  import { onScopeDispose, shallowRef, watch } from 'vue';
  import { useRouter } from 'vue-router';
  import { messageApi } from '/@/api/notification/message-api';
  import { lookupWork } from '/@/composables/use-work-target';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { MessageItem } from '/@/types/notification/message-types';
  import type { WorkItem } from '/@/types/workspace/workspace-types';
  import { workLocation, workMessageKey, workLabels } from '/@/utils/workspace-utils';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const user = useUserStore();
  const router = useRouter();
  const emit = defineEmits<{ refresh: [] }>();
  const detail = shallowRef<MessageItem>();
  const item = shallowRef<WorkItem>();
  const loading = shallowRef(false);
  const visible = shallowRef(false);
  let generation = 0;
  function close() {
    generation++;
    visible.value = false;
    detail.value = item.value = undefined;
  }
  watch(() => user.token, close, { flush: 'sync' });
  onScopeDispose(close);

  async function show(row: MessageItem) {
    close();
    const request = generation;
    const token = user.token;
    const current = () => request === generation && user.isCurrentSession(token);
    visible.value = loading.value = true;
    try {
      // Even a previously read reminder may now belong to someone else.
      if (row.workCompanyId != null) {
        const key = workMessageKey(row);
        const target = key && await lookupWork(key);
        if (!current() || !target?.canAct || !workLocation(target)) return;
        item.value = target;
      }
      if (!row.readFlag) await messageApi.updateReadFlag(row.messageId);
      if (current()) detail.value = row;
    } catch (error) {
      if (current()) errorReporter.captureError(error);
    } finally {
      if (current()) {
        loading.value = false;
        if (!row.readFlag || row.workCompanyId != null) {
          user.queryUnreadMessageCount();
          emit('refresh');
        }
      }
    }
  }
  function open() {
    const location = item.value && workLocation(item.value);
    if (!location || !user.isCurrentSession()) return;
    close();
    router.push(location);
  }

  defineExpose({ show });
</script>

<template>
  <a-modal :open="visible" :width="680" :title="$ui('消息内容')" destroy-on-close @cancel="close">
    <a-spin v-if="loading" />
    <a-result v-else-if="!detail" status="warning" :title="$ui('事项已更新或已无权查看')" />
    <a-descriptions v-else bordered :column="1" size="small">
      <a-descriptions-item :label="$ui('类型')">{{ $ui($enumPlugin.getDescByValue('MESSAGE_TYPE_ENUM', detail.messageType)) }}</a-descriptions-item>
      <a-descriptions-item :label="$ui('发送时间')">{{ detail.createTime }}</a-descriptions-item>
      <a-descriptions-item :label="$ui('标题')">{{ item ? $ui(detail.title) : detail.title }}</a-descriptions-item>
      <a-descriptions-item :label="$ui('内容')"><span class="body">{{ item ? $ui(detail.content) : detail.content }}</span></a-descriptions-item>
      <a-descriptions-item v-if="item" :label="$ui('事项类型')">
        {{ $ui(workLabels[item.kind]) }} · {{ item.openingTitle || $ui('匿名筛选') }}
      </a-descriptions-item>
    </a-descriptions>
    <template #footer>
      <a-button @click="close">{{ $ui('关闭') }}</a-button>
      <a-button v-if="detail && item" type="primary" @click="open">{{ $ui('办理') }}</a-button>
    </template>
  </a-modal>
</template>

<style scoped>
  .body { white-space: pre-wrap; overflow-wrap: anywhere; }
</style>
