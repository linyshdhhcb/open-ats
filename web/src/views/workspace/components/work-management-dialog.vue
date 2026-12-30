<script setup lang="ts">
  import dayjs, { type Dayjs } from 'dayjs';
  import { shallowRef } from 'vue';
  import { workbenchApi } from '/@/api/workbench/workbench-api';
  import { useConfirmedCommand, type CommandEvents } from '/@/composables/use-confirmed-command';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { WorkAction, WorkItem, WorkScope } from '/@/types/workspace/workspace-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { beijingMinute, canManage, deadlineInstant, workDay, workLabels } from '/@/utils/workspace-utils';

  const props = defineProps<{ item: WorkItem; action: WorkAction; scope: WorkScope }>();
  const emit = defineEmits<CommandEvents<void>>();
  const user = useUserStore();
  const remind = props.action === 'remind';
  const stamp = shallowRef(props.item.dueAt ? beijingMinute(props.item.dueAt) : undefined);
  const timeOptions = { format: 'HH:mm', defaultValue: dayjs().hour(17).minute(0).second(0) };
  function disabledDate(day: Dayjs) {
    return day.day() === 0 || day.day() === 6 || day.format('YYYY-MM-DD') < workDay(new Date().toISOString());
  }
  function disabledTime() {
    return {
      disabledHours: () => [0, 1, 2, 3, 4, 5, 6, 7, 8, 19, 20, 21, 22, 23],
      disabledMinutes: (hour: number) => hour === 18 ? Array.from({ length: 59 }, (_, index) => index + 1) : [],
    };
  }
  const { locked, sending, retry, problem, save } = useConfirmedCommand<void>(() => {
    const { ownerId, itemKey, companyId, dueAt: expectedDueAt } = props.item;
    const key = { companyId, itemKey, ownerId };
    if (remind) {
      const body = { ...key, requestId: requestId() };
      return () => workbenchApi.remind(body);
    }
    const dueAt = deadlineInstant(stamp.value);
    if (!dueAt) return '请选择未来的工作时间';
    if (expectedDueAt && Date.parse(dueAt) === Date.parse(expectedDueAt)) return '请选择新的截止时间';
    return () => workbenchApi.deadline({ ...key, dueAt, expectedDueAt });
  }, () => canManage(props.item, props.action, props.scope, user.employeeId, hasWebPermission('workbench:remind')), emit,
    '操作结果未知。请按原请求重试，或关闭后刷新核对。');
</script>

<template>
  <a-modal open :title="remind ? $ui('催办') : $ui('设置期限')" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" @cancel="emit('close')" @ok="save"
    :ok-text="retry ? $ui('按原请求重试') : remind ? $ui('发送催办') : $ui('保存')">
    <p>{{ item.openingTitle || $ui('匿名筛选') }} · {{ $ui(workLabels[item.kind]) }} · {{ item.ownerName }}</p>
    <p v-if="remind">{{ $ui('将向当前负责人发送一条站内催办消息。') }}</p>
    <a-form v-else layout="vertical">
      <a-form-item :label="$ui('截止时间')" required :extra="$ui('北京时间，周一至周五 09:00–18:00')">
        <a-date-picker v-model:value="stamp" format="YYYY-MM-DD HH:mm" value-format="YYYY-MM-DD HH:mm" :show-time="timeOptions"
          :show-now="false" :disabled="locked" :disabled-date="disabledDate" :disabled-time="disabledTime" :aria-label="$ui('截止时间')" />
      </a-form-item>
    </a-form>
    <a-alert v-if="problem" type="warning" show-icon :message="$ui(problem)" />
  </a-modal>
</template>
