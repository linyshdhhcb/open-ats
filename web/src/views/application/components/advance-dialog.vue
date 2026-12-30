<script setup lang="ts">
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { AdvanceApplication, ApplicationReceipt, BoardCard } from '/@/types/application/application-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { displayStage } from '/@/utils/application-stage-utils';
  import { cancelStage, stageFailure, advanceBody, availableTargets, canAdvance, type BoardAccess } from '../board-policy';

  const props = defineProps<{ row: BoardCard; access: BoardAccess }>();
  const emit = defineEmits<{ saved: [receipt: ApplicationReceipt]; denied: []; conflict: []; close: [] }>();
  const user = useUserStore();
  const token = user.token;
  const normal = computed(() => availableTargets(props.access, props.row));
  const conditional = computed(() => availableTargets(props.access, props.row, true)
    .filter(target => !normal.value.some(item => item.targetStage === target.targetStage)));
  const targets = computed(() => [...normal.value, ...conditional.value]);
  const destination = shallowRef(targets.value.length === 1 ? targets.value[0].targetStage : undefined);
  const options = computed(() => targets.value.map(target => ({
    label: target.label + ' · ' + target.targetStage, value: target.targetStage,
  })));
  const selected = computed(() => targets.value.find(target => target.targetStage === destination.value));
  const needsWaivers = computed(() => conditional.value.some(target => target.targetStage === destination.value));
  const waiverReasons = ref<Record<number, string>>({});
  const waived = ref<number[]>([]);
  const reasonCode = shallowRef<string>();
  const reasons = computed(() => selected.value?.reasons.map(item => ({ label: item.label, value: item.code })));
  const needsNote = computed(() => selected.value?.reasons.some(item => item.code === reasonCode.value && item.needsNote));
  const problem = shallowRef('');
  const reason = shallowRef('');
  watch(destination, () => { reasonCode.value = undefined; reason.value = ''; waiverReasons.value = {}; waived.value = []; problem.value = ''; });
  const sending = shallowRef(false);
  const retry = shallowRef<AdvanceApplication>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function current() {
    return !disposed && user.isCurrentSession(token) && canAdvance(props.access, props.row);
  }
  async function save() {
    if (!current() || sending.value) return;
    if (needsWaivers.value && props.row.missingReviews?.some(item => !waived.value.includes(item.participationId)
      || !waiverReasons.value[item.participationId]?.trim())) {
      problem.value = '请逐项勾选缺评人员并填写豁免原因';
      return;
    }
    const body = retry.value ?? advanceBody(props.access, props.row, reason.value, requestId(), destination.value, reasonCode.value,
      needsWaivers.value ? waiverReasons.value : undefined);
    if (!body) {
      problem.value = '请选择有效目标阶段，填写该路径要求的原因和说明。';
      return;
    }
    problem.value = '';
    sending.value = true;
    try {
      const result = (await applicationApi.advance(body)).data;
      if (!current()) return;
      if (result.applicationId === body.applicationId && result.stage === body.targetStage &&
        result.flowVersion === body.flowVersion && result.visitId && result.visitId !== body.visitId) emit('saved', result);
      else emit('conflict');
    } catch (error) {
      if (!current()) return;
      const outcome = stageFailure(error);
      if (outcome === 'retry') retry.value = body;
      else if (outcome === 'denied') emit('denied');
      else emit('conflict');
    } finally {
      sending.value = false;
    }
  }
</script>

<template>
  <a-modal open :title="$ui('推进应聘阶段')" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-text="retry ? $ui('按原请求重试') : needsWaivers ? $ui('确认豁免并推进') : $ui('确认推进')"
    @cancel="cancelStage(!!retry) === 'conflict' ? emit('conflict') : emit('close')" @ok="save">
    <p><strong>{{ row.name }}</strong> {{ $ui('· 职位 #') }}{{ row.openingId }} {{ $ui('· 应聘 #') }}{{ row.applicationId }}</p>
    <p>{{ $ui('流程 v') }}{{ row.flowVersion }} {{ $ui('· 当前阶段') }} {{ $ui(displayStage(row)) }} {{ $ui('· 访问 #') }}{{ row.visitId }}</p>
    <a-form layout="vertical" :disabled="sending || !!retry" @submit.prevent>
      <a-form-item :label="$ui('目标阶段')" required>
        <a-select v-model:value="destination" :aria-label="$ui('目标阶段')" :options="options" :placeholder="$ui('请选择下一阶段')" />
      </a-form-item>
      <a-form-item v-if="reasons?.length" :label="$ui('推进原因')" :required="selected?.reasonRequired">
        <a-select v-model:value="reasonCode" :aria-label="$ui('推进原因')" :options="reasons" :placeholder="$ui('选择原因')" allow-clear />
      </a-form-item>
      <a-form-item :label="$ui('补充说明')" :required="needsNote">
        <a-textarea v-model:value="reason" :aria-label="$ui('补充说明')" :rows="3" :maxlength="200" show-count
          :placeholder="$ui('请勿填写联系方式等敏感信息')" />
      </a-form-item>
      <template v-if="needsWaivers">
        <a-alert type="warning" show-icon :message="$ui('本次推进将豁免以下缺评，仍按缺评统计。')" />
        <a-checkbox-group v-model:value="waived" class="waivers">
          <div v-for="item in row.missingReviews" :key="item.participationId" class="waiver-person">
            <a-checkbox :value="item.participationId">
              {{ $ui('面试轮次') }} {{ item.roundNo }} · {{ item.reviewerName }} · {{ $ui('豁免缺评') }}
            </a-checkbox>
            <a-form-item v-if="waived.includes(item.participationId)" :label="$ui('豁免原因')" required>
              <a-textarea v-model:value="waiverReasons[item.participationId]"
                :aria-label="$ui('豁免原因') + ' · ' + item.reviewerName" :rows="2" :maxlength="200" show-count />
            </a-form-item>
          </div>
        </a-checkbox-group>
      </template>
    </a-form>
    <p>{{ $ui('推进不会自动安排面试。') }}</p>
    <a-alert v-if="problem" v-focus-error="problem" type="warning" :message="$ui(problem)" />
    <a-alert v-if="retry" type="warning" show-icon :message="$ui('结果未知，请按原请求重试。关闭后请先刷新核对阶段。')" />
  </a-modal>
</template>

<style scoped lang="less">
  .waivers { display: block; margin-top: 12px; }
  .waiver-person + .waiver-person { margin-top: 12px; }
  strong { overflow-wrap: anywhere; }
  .ant-alert { margin-top: 20px; }
</style>
