<script setup lang="ts">
  import { ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { interviewApi } from '/@/api/interview/interview-api';
  import type { Interview } from '/@/types/interview/interview-types';
  import { ui } from '/@/i18n/ui';
  import { localTime } from '../schedule-policy';

  const props = defineProps<{ row: Interview }>();
  const emit = defineEmits<{ close: []; refresh: [] }>();
  const action = ref<'RESCHEDULE' | 'CANCEL'>('RESCHEDULE');
  const zone = ref(props.row.zoneId);
  const start = ref(localTime(props.row.startsAt, zone.value).replace(' ', 'T'));
  const offset = ref('');
  const busy = ref(false);
  async function submit() {
    if (busy.value) return;
    busy.value = true;
    try {
      await interviewApi.arrangement({ participationId: props.row.participationId, expectedVersion: props.row.arrangementVersion,
        action: action.value, ...(action.value === 'RESCHEDULE' && {
          startLocal: start.value.trim().replace(' ', 'T'), zoneId: zone.value.trim(), startOffset: offset.value.trim() || undefined,
        }) });
      message.success(ui('面试安排已更新'));
      emit('close');
    } catch {
      // API errors are surfaced by the shared client; never retry with a newer version implicitly.
      emit('close');
    } finally {
      busy.value = false;
      emit('refresh');
    }
  }
</script>

<template>
  <a-modal open :title="$ui('调整面试')" :confirm-loading="busy" :mask-closable="false"
    :closable="!busy" :cancel-button-props="{ disabled: busy }" @ok="submit" @cancel="emit('close')">
    <p>{{ row.candidateName }} · {{ $ui('面试轮次') }} {{ row.roundNo }} · {{ localTime(row.startsAt, row.zoneId) }} ({{ row.zoneId }})</p>
    <a-form layout="vertical" :disabled="busy">
      <a-form-item>
        <a-radio-group v-model:value="action">
          <a-radio-button value="RESCHEDULE">{{ $ui('改期') }}</a-radio-button>
          <a-radio-button value="CANCEL">{{ $ui('取消本轮') }}</a-radio-button>
        </a-radio-group>
      </a-form-item>
      <template v-if="action === 'RESCHEDULE'">
        <a-form-item :label="$ui('开始时间')" required>
          <a-input v-model:value="start" placeholder="2030-11-03T01:30:00" :maxlength="19" />
        </a-form-item>
        <a-form-item :label="$ui('当地时区（IANA）')" required><a-input v-model:value="zone" placeholder="Asia/Shanghai" /></a-form-item>
        <a-form-item :label="$ui('开始偏移')" :extra="$ui('夏令时结束时，同一时间可能出现两次。遇到这种情况，请填写对应的 UTC 偏移。')">
          <a-input v-model:value="offset" placeholder="-04:00" />
        </a-form-item>
      </template>
      <a-alert v-else type="warning" show-icon :message="$ui('确认后，本轮旧邀请立即失效。')" />
    </a-form>
  </a-modal>
</template>
