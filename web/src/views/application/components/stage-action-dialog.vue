<script setup lang="ts">
  import { vFocusError } from '/@/directives/focus-error-directive';
  import type { Dayjs } from 'dayjs';
  import { computed, shallowRef, watch } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import type { ApplicationReceipt, BoardCard, StageAction } from '/@/types/application/application-types';
  import { displayStage } from '/@/utils/application-stage-utils';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { pauseBody, resumeBody, reviewToday, cancelStage, stageFailure, actionKey, actionMenus, actionLabels, withdrawBody, returnBody, reactivateBody, eliminateBody, type BoardAccess } from '../board-policy';

  const props = defineProps<{ row: BoardCard; access: BoardAccess; action: StageAction }>();
  const emit = defineEmits<{ saved: [receipt: ApplicationReceipt]; denied: []; conflict: []; close: [] }>();
  const { action } = props;
  const label = actionLabels[action];
  const impact = {
    PAUSE: '暂停期间保留当前阶段和访问，仅允许撤回、恢复和原场次补录。复核日到期不会自动恢复。',
    RESUME: '恢复后沿用原访问，旧录用草稿仍然失效。如有需要请重新拟稿。',
    WITHDRAW: '登记本人撤回会终结此应聘。其他职位的应聘不受影响，已撤回记录不能重新激活。',
    RETURN: '退回会结束当前访问。原场次和评价仅保留在历史中，旧稿不能继续发放。',
    ELIMINATE: '淘汰会结束本次应聘，原访问和场次将保留为历史。确认原因后再提交。',
    REACTIVATE: '激活将沿用原流程版本并新建阶段访问。旧面试和旧稿仍保留在原访问中。',
  };
  const key = computed(() => hasWebPermission('application:board') && hasWebPermission(actionMenus[action])
    ? actionKey(props.access, props.row, action) ?? null : null);
  const { data, loading, capture, refresh } = useAuthorizedQuery(() => key.value,
    async body => (await applicationApi.actionPreview({ ...body, action })).data, () => emit('denied'));
  const stage = shallowRef('');
  const code = shallowRef('');
  const note = shallowRef('');
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const evidence = shallowRef('');
  const condition = shallowRef('');
  const review = shallowRef('');
  const confirmed = shallowRef<number[]>([]);
  const verified = shallowRef('');
  const intent = action === 'REACTIVATE' || action === 'WITHDRAW';
  const useTarget = action === 'RETURN' || action === 'REACTIVATE';
  const retry = shallowRef<{ send: () => ReturnType<typeof applicationApi.returnStage>; target: string }>();
  const allowed = computed(() => data.value?.allowed === true && data.value.blockers.length === 0 &&
    (action === 'PAUSE' ? Array.isArray(data.value.dispositions) && !!data.value.handlerAssignmentId &&
      data.value.handlerAssignmentId === props.access.handlerAssignmentId && data.value.reasons.length > 0 :
      action === 'RESUME' ? !!props.row.pauseId && data.value.pauseId === props.row.pauseId :
      useTarget ? data.value.targets.length > 0 : data.value.reasons.length > 0));
  const options = computed(() => data.value?.targets.map(row => ({ label: row.label + ' · ' + row.targetStage, value: row.targetStage })));
  const selected = computed(() => data.value?.targets.find(row => row.targetStage === stage.value));
  const dictionary = computed(() => useTarget ? selected.value?.reasons : data.value?.reasons);
  const reasons = computed(() => dictionary.value?.map(row => ({ label: row.label, value: row.code })));
  const needsNote = computed(() => dictionary.value?.some(row => row.code === code.value && row.needsNote));
  watch(data, preview => {
    confirmed.value = [];
    if (!preview) return;
    if (!selected.value) stage.value = preview.targets.length === 1 ? preview.targets[0].targetStage : '';
    if (action === 'WITHDRAW') code.value = 'WITHDRAW';
    else if (!reasons.value?.some(row => row.value === code.value)) code.value = '';
  });
  watch(stage, () => { code.value = note.value = problem.value = ''; }, { flush: 'sync' });

  function prepare() {
    const preview = data.value;
    if (!preview) return '请重新核对影响';
    const { access, row } = props;
    if (action === 'PAUSE') {
      const input = pauseBody(access, row, preview, code.value, note.value, condition.value, review.value, confirmed.value, requestId());
      return typeof input === 'string' ? input : { send: () => applicationApi.pause(input), target: row.stage };
    }
    if (action === 'RESUME') {
      const input = resumeBody(access, row, preview, evidence.value, requestId());
      return typeof input === 'string' ? input : { send: () => applicationApi.resume(input), target: row.stage };
    }
    if (action === 'WITHDRAW') {
      const input = withdrawBody(access, row, preview, note.value, evidence.value, verified.value, requestId());
      const target = preview.withdrawalPending ? row.stage : 'WITHDRAWN';
      return typeof input === 'string' ? input : { send: () => applicationApi.withdraw(input), target };
    }
    if (action === 'ELIMINATE') {
      const input = eliminateBody(access, row, preview, code.value, requestId(), note.value);
      return typeof input === 'string' ? input : { send: () => applicationApi.eliminate(input), target: 'ELIMINATED' };
    }
    if (action === 'REACTIVATE') {
      const input = reactivateBody(access, row, preview, stage.value, evidence.value, verified.value, requestId());
      return typeof input === 'string' ? input : { send: () => applicationApi.reactivate(input), target: input.targetStage };
    }
    const input = returnBody(access, row, preview, stage.value, code.value, note.value, requestId());
    return typeof input === 'string' ? input : { send: () => applicationApi.returnStage(input), target: input.targetStage };
  }

  async function save() {
    if (!allowed.value || !data.value || sending.value || !key.value || loading.value) return;
    const valid = capture();
    const visit = key.value;
    const body = retry.value ?? prepare();
    if (typeof body === 'string') {
      problem.value = body;
      return;
    }
    sending.value = true;
    problem.value = '';
    try {
      const result = (await body.send()).data;
      if (!valid()) return;
      const pending = action === 'WITHDRAW' && body.target === props.row.stage;
      const validVisit = action === 'PAUSE' || action === 'RESUME'
        ? result.visitId === visit.visitId && result.version > visit.expectedVersion &&
          (action === 'PAUSE' ? !!result.pauseId : result.pauseId === props.row.pauseId)
        : pending ? result.withdrawalPending === true && result.visitId === visit.visitId
        : action === 'ELIMINATE' || action === 'WITHDRAW' ? result.visitId == null && !result.withdrawalPending
        : result.visitId && result.visitId !== visit.visitId;
      if (result.applicationId !== visit.applicationId || result.flowVersion !== visit.flowVersion ||
        result.stage !== body.target || !validVisit) emit('conflict');
      else emit('saved', result);
    } catch (error) {
      if (!valid()) return;
      const outcome = stageFailure(error);
      if (outcome === 'denied') return emit('denied');
      if (outcome === 'conflict') {
        emit('conflict');
      } else {
        retry.value = body;
        problem.value = label + '结果未知。按原请求重试，或关闭并刷新看板后核对最新阶段。';
      }
    } finally {
      sending.value = false;
    }
  }
</script>

<template>
  <a-modal open :title="label + $ui('应聘')" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-button-props="{ disabled: !allowed, danger: action === 'ELIMINATE' || action === 'WITHDRAW' }"
    :ok-text="retry ? '按原请求重试' : '确认' + label" @cancel="cancelStage(!!retry, !!data) === 'conflict' ? emit('conflict') : emit('close')" @ok="save">
    <p><strong>{{ row.name }}</strong> {{ $ui('· 职位 #') }}{{ row.openingId }} {{ $ui('· 应聘 #') }}{{ row.applicationId }} {{ $ui('· 流程 v') }}{{ row.flowVersion }}</p>
    <p>{{ $ui('当前阶段') }} {{ $ui(displayStage(row)) }} · {{ action === 'REACTIVATE' ? $ui('原终结访问') : $ui('访问') }} #{{ key?.visitId }}</p>
    <a-spin v-if="loading" />
    <template v-else-if="data">
      <a-alert v-if="!allowed" type="warning" :message="$ui('暂时无法') + label" :description="data.blockers.join('；') || $ui('当前没有符合条件的选项。')" />
      <a-alert v-for="warning in data.warnings" :key="warning" type="warning" :message="warning" />
      <template v-if="allowed">
        <a-alert v-if="data.withdrawalPending" type="warning" :message="$ui('撤回后承诺待核实，继续占用名额')"
          :description="$ui('当前阶段和访问保持不变。不得接受或确认到岗，待答复时仍可据实登记拒绝。')" />
        <a-alert v-else type="info" :message="impact[action]" />
        <a-form layout="vertical" :disabled="sending || !!retry" @submit.prevent>
          <a-form-item v-if="useTarget" :label="label + $ui('阶段')" required>
            <a-select v-model:value="stage" :options="options" :aria-label="label + $ui('阶段')" />
          </a-form-item>
          <a-form-item v-if="action !== 'REACTIVATE' && action !== 'RESUME'" :label="label + $ui('原因')" required>
            <a-select v-model:value="code" :options="reasons" :aria-label="label + $ui('原因')" :disabled="sending || !!retry || action === 'WITHDRAW' || (action === 'RETURN' && !selected)" />
          </a-form-item>
          <template v-if="intent">
            <a-form-item :label="$ui('本人意向依据编号')" required
              :extra="$ui('以字母或数字开头，允许点、下划线和短横线，最多 120 字。请勿填写网址或文件路径。')">
              <a-input v-model:value="evidence" :aria-label="$ui('本人意向依据编号')" :maxlength="120" show-count
                :placeholder="$ui('核实本人意向后，填写凭证编号')" />
            </a-form-item>
            <a-form-item :label="$ui('核实时间（北京）')" required>
              <a-input v-model:value="verified" :aria-label="$ui('核实时间（北京）')" :maxlength="19" placeholder="YYYY-MM-DD HH:mm:ss" />
            </a-form-item>
          </template>
          <a-form-item v-if="action !== 'REACTIVATE' && action !== 'RESUME' && !data.withdrawalPending" :label="$ui('补充说明')" :required="needsNote">
            <a-textarea v-model:value="note" :rows="3" :maxlength="200" show-count :aria-label="$ui('补充说明')" :aria-invalid="problem.includes('补充说明')"
              :placeholder="$ui('请勿填写联系方式、薪资和简历内容')" />
          </a-form-item>
          <template v-if="action === 'PAUSE'">
            <a-form-item :label="$ui('恢复条件')" required>
              <a-textarea v-model:value="condition" :aria-label="$ui('恢复条件')" :aria-invalid="problem.includes('恢复条件')" :maxlength="200" :rows="2" show-count />
            </a-form-item>
            <a-form-item :label="$ui('复核日期（北京）')" html-for="pause-review-date" required>
              <a-date-picker id="pause-review-date" v-model:value="review" value-format="YYYY-MM-DD"
                :disabled-date="(day: Dayjs) => day.format('YYYY-MM-DD') < reviewToday()" />
            </a-form-item>
            <a-form-item :label="$ui('跟进人')" required>
              <a-radio-group :value="data.handlerAssignmentId" :aria-label="$ui('跟进人')">
                <a-radio :value="data.handlerAssignmentId">{{ $ui('本人（负责人分工 #') }}{{ data.handlerAssignmentId }}）</a-radio>
              </a-radio-group>
            </a-form-item>
            <a-form-item v-if="data.dispositions?.length" :label="$ui('逐项确认处理方式')" required>
              <a-checkbox-group v-model:value="confirmed">
                <div v-for="(item, i) in data.dispositions" :key="item.type + item.id">
                  <a-checkbox :value="i">
                    {{ item.type === 'INTERVIEW' ? $ui('保留原场面试，允许补录') : $ui('录用草稿失效，恢复后需重拟') }}
                    #{{ item.id }} · v{{ item.version }} <span v-if="item.handlerAssignmentId">{{ $ui('· 分工 #') }}{{ item.handlerAssignmentId }}</span>
                  </a-checkbox>
                </div>
              </a-checkbox-group>
            </a-form-item>
          </template>
          <template v-if="action === 'RESUME'">
            <p v-for="item in data.dispositions" :key="item.type + item.id">
              {{ item.type === 'INTERVIEW' ? $ui('保留原场面试') : $ui('旧草稿不再生效') }} #{{ item.id }} · v{{ item.version }}
            </p>
            <p>{{ $ui('暂停 #') }}{{ data.pauseId }} {{ $ui('· 复核日期') }} {{ data.reviewDate }}</p>
            <p v-if="data.resumeCondition">{{ $ui('恢复条件 ·') }} {{ data.resumeCondition }}</p>
            <a-form-item :label="$ui('恢复依据编号')" required :extra="$ui('以字母或数字开头，允许点、下划线和短横线。请勿填写网址或文件路径。')">
              <a-input v-model:value="evidence" :aria-label="$ui('恢复依据编号')" :aria-invalid="problem.includes('恢复依据编号')" :maxlength="120" show-count />
            </a-form-item>
          </template>
        </a-form>
      </template>
    </template>
    <a-alert v-else type="warning" :message="$ui('无法核对办理影响，请关闭窗口刷新看板。')" />
    <a-button v-if="data && !loading && !retry && !sending" type="link" @click="refresh">{{ $ui('重新核对影响') }}</a-button>
    <a-alert v-if="problem" v-focus-error="problem" type="error" role="alert" :message="problem" />
  </a-modal>
</template>

<style scoped>
  .ant-alert { margin-bottom: 12px; }
  strong { overflow-wrap: anywhere; }
</style>
