<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { displayTime } from '/@/utils/application-stage-utils';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import type { OpeningDetail, CapacityAction, SeatChange, FullNoticeChange } from '/@/types/opening/opening-types';
  import { canManageSeat, capacityBody, capacityLabels, capacityMenus, seatGroups } from '../opening-policy';

  const props = defineProps<{ opening: OpeningDetail; company: RecruitingCompany; current: () => boolean;
    action: CapacityAction; seatId?: number }>();
  const emit = defineEmits<{ close: []; refresh: []; denied: [] }>();
  const user = useUserStore();
  const { action, seatId } = props;
  const label = capacityLabels[action];
  const seat = computed(() => props.opening.seats.find(row => row.seatId === seatId));
  const reason = shallowRef('');
  const busy = shallowRef(false);
  const problem = shallowRef('');
  const retry = shallowRef<SeatChange | FullNoticeChange>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function allowed() {
    return !disposed && props.current() && hasWebPermission('opening:query') && hasWebPermission(capacityMenus[action]) &&
      canManageSeat(props.company, user.employeeId, props.opening, action, seatId);
  }
  async function save() {
    if (busy.value || !allowed()) return;
    const body = retry.value ?? capacityBody(props.company, user.employeeId, props.opening, action, seatId, reason.value, requestId());
    if (typeof body === 'string') {
      problem.value = body;
      return;
    }
    busy.value = true;
    problem.value = '';
    try {
      const result = 'fullFactId' in body ? await openingApi.ackFullNotice(body) :
        action === 'freezeSeat' ? await openingApi.freezeSeat(body) : await openingApi.unfreezeSeat(body);
      if (!allowed()) return;
      const expected = 'fullFactId' in body ? body.fullFactId : body.freezeId;
      const next = 'fullFactId' in body ? body.expectedVersion + 1 : body.expectedSeatVersion + 1;
      if (result.data.openingId === body.openingId && result.data.version === body.expectedVersion + 1 &&
        result.data.resultVersion === next && result.data.resultId > 0 && (!expected || result.data.resultId === expected))
        message.success(label + '已登记，当前状态以刷新后的详情为准');
      else message.warning(ui('回执不匹配，请核对最新职位信息'));
      emit('refresh');
    } catch (error) {
      if (!allowed()) return;
      const response = error as { data?: { code?: number; msg?: string }; response?: { status?: number } };
      if (response?.data?.code === 30005 || response?.response?.status === 403) return emit('denied');
      if (typeof response?.data?.code === 'number') {
        message.warning(response.data.msg || '状态已变化，请核对最新详情');
        emit('refresh');
      } else {
        retry.value = body;
        problem.value = '结果未知，请按原请求重试，或关闭后核对最新详情。';
      }
    } finally {
      if (!disposed) busy.value = false;
    }
  }
</script>

<template>
  <a-modal v-if="allowed()" open :title="seat ? label + $ui('席位') : $ui('处理满额提示')" :mask-closable="false"
    :closable="!busy" :keyboard="!busy" :cancel-button-props="{ disabled: busy }" :confirm-loading="busy"
    :ok-text="retry ? '按原请求重试' : seat ? '确认' + label : label" @ok="save"
    @cancel="retry ? emit('refresh') : emit('close')">
    <p>{{ opening.title }} {{ $ui('· 职位 #') }}{{ opening.openingId }} {{ $ui('· 轮次 #') }}{{ opening.periodId }}</p>
    <template v-if="seat">
      <p>{{ $ui('第') }} {{ seat.seatNo }} {{ $ui('席 · 名额 #') }}{{ seat.seatId }} · {{ seatGroups[seat.groupCode] }}{{ seat.frozen ? $ui(' · 已冻结') : '' }}</p>
      <a-alert type="warning" :message="seat.frozen ? $ui('仅解除本次冻结，仍有承诺或异常时不能再次发放。') :
        $ui('冻结后不可新发放。既有承诺、答复和到岗仍按原约办理，不影响职位收件。')" />
      <a-form layout="vertical">
        <a-form-item :label="label + $ui('原因')" required>
          <a-textarea v-model:value="reason" :aria-label="label + $ui('原因')" :rows="3" show-count :maxlength="200"
            :disabled="busy || !!retry" :placeholder="$ui('请勿填写薪资、联系方式等敏感信息')" />
        </a-form-item>
      </a-form>
    </template>
    <template v-else>
      <p>{{ $ui('本轮') }} {{ opening.effectiveCount }} {{ $ui('席均已到岗。') }}<span v-if="opening.fullNotifiedAt">{{ $ui('提示于') }} {{ displayTime(opening.fullNotifiedAt) }}{{ $ui('（北京）。') }}</span></p>
      <a-alert type="info" :message="$ui('仅结束这一次提示。职位保持当前状态，不自动停收或关岗。')" />
    </template>
    <a-alert v-if="problem" v-focus-error="problem" type="error" :message="problem" role="alert" />
  </a-modal>
</template>

<style scoped>
  .ant-alert { margin-bottom: 16px; }
</style>
