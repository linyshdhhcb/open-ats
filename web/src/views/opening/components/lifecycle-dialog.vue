<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { openingApi } from '/@/api/opening/opening-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import type { Opening } from '/@/types/opening/opening-types';
  import type { LifecycleAction, Disposition, WorkKind, ReopenBody, CloseBody, DispositionBody } from '/@/types/opening/lifecycle-types';
  import { readableGrants } from '../opening-policy';
  import { canAct, lifecycleAccess, lifecycleBody, completePreview, selection, decisionOptions, commandLabels, states, workKinds,
    type Choice } from '../lifecycle-policy';

  const props = defineProps<{ company: RecruitingCompany; opening: Opening; current: () => boolean;
    action: LifecycleAction; disposition?: Disposition }>();
  const emit = defineEmits<{ close: []; refresh: []; denied: [] }>();
  const user = useUserStore();
  const { action, disposition } = props;
  const label = commandLabels[action];
  const closing = action === 'close';
  const access = () => lifecycleAccess(props.opening,
    readableGrants(props.company, user.employeeId, props.opening), hasWebPermission);
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  const allowed = () => !disposed && props.current() && canAct(access(), action, disposition);
  const query = computed(() => closing && allowed() ? { openingId: props.opening.openingId, periodId: props.opening.periodId,
    expectedVersion: props.opening.version } : null);
  const { data: preview, loading, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const result = (await openingApi.closePreview(key)).data;
    if (!completePreview(result)) throw Error('无法核实完整事项清单');
    return result;
  }, () => emit('denied'));
  const busy = shallowRef(false);
  const problem = shallowRef('');
  const reason = shallowRef('');
  const evidence = shallowRef('');
  const retry = shallowRef<ReopenBody | CloseBody | DispositionBody>();
  const locked = computed(() => busy.value || !!retry.value);
  const choices = ref<Choice[]>([]);
  const kind = shallowRef<WorkKind>();
  const page = shallowRef(1);
  const pageSize = 8;
  const kinds = computed(() => Object.entries(workKinds).map(([value, label]) => ({ value, label: ui(label) })));
  const disabled: Record<string, string> = { MESSAGE: '消息通知', PUBLISH: '职位发布' };
  watch(preview, data => {
    page.value = 1;
    kind.value = undefined;
    problem.value = '';
    choices.value = data?.items.map(() => ({ resolutionRef: '' })) ?? [];
  }, { flush: 'sync' });
  watch(kind, () => { page.value = 1; }, { flush: 'sync' });
  const items = computed(() => (preview.value?.items ?? []).map((item, index) => ({ item, index, options: decisionOptions(item) })));
  const filtered = computed(() => items.value.filter(({ item }) => !kind.value || item.objectType === kind.value));
  const visible = computed(() => filtered.value.slice((page.value - 1) * pageSize, page.value * pageSize));
  const missing = computed(() => items.value.filter(({ item, index }) => !selection(item, choices.value[index])));
  const blocked = computed(() => closing ? !preview.value?.previewDigest || !!preview.value.blockers.length ||
    !!missing.value.length : action === 'reopen' && !props.opening.availableCount);
  function jump() {
    kind.value = undefined;
    page.value = Math.floor(missing.value[0].index / pageSize) + 1;
  }
  const closingRequest = (body: ReopenBody): body is CloseBody => 'dispositions' in body && 'previewDigest' in body;
  const dispositionRequest = (body: ReopenBody): body is DispositionBody => 'dispositionId' in body;
  async function save() {
    if (!allowed() || busy.value || loading.value || (!retry.value && blocked.value)) return;
    const body = retry.value ?? lifecycleBody(props.opening, access(), action, reason.value, requestId(), disposition,
      evidence.value, preview.value, choices.value);
    if (typeof body === 'string') {
      problem.value = body;
      return;
    }
    busy.value = true;
    problem.value = '';
    try {
      const response = closingRequest(body) ? await openingApi.close(body) :
        dispositionRequest(body) ? action === 'resolveDisposition' ? await openingApi.resolveDisposition(body) :
          await openingApi.reassignDisposition(body) : await openingApi.reopen(body);
      if (!allowed()) return;
      const result = response.data;
      const expected = dispositionRequest(body) ? body.dispositionId : result.periodId;
      if (result.resultId !== expected || result.openingId !== body.openingId || (action === 'reopen' ? !result.periodId || result.periodId === body.periodId :
        result.periodId !== body.periodId)) message.warning(ui('回执轮次不匹配，请核对最新职位状态'));
      else message.success(label + '回执 · 职位 #' + result.openingId + ' · 轮次 #' + result.periodId + '，当前状态以刷新后为准');
      emit('refresh');
    } catch (error) {
      if (!allowed()) return;
      const failure = error as { data?: { code?: number; msg?: string }; response?: { status?: number } };
      if (failure?.data?.code === 30005 || failure?.response?.status === 403) return emit('denied');
      if (typeof failure?.data?.code === 'number') {
        message.warning(failure.data.msg || '办理范围已变化，请重新核实');
        emit('refresh');
      } else {
        retry.value = body;
        problem.value = '结果未知，请按原请求重试，或关闭后先核实最新状态。';
      }
    } finally {
      busy.value = false;
    }
  }
</script>

<template>
  <a-modal v-if="allowed()" open :title="closing ? $ui('关岗预览') : label" :width="closing ? 730 : 510" :mask-closable="false"
    :keyboard="!busy" :closable="!busy" :cancel-button-props="{ disabled: busy }" :confirm-loading="busy"
    :ok-button-props="{ disabled: loading || (!retry && blocked), danger: closing }"
    :ok-text="retry ? '按原请求重试' : '确认' + label" @ok="save" @cancel="retry ? emit('refresh') : emit('close')">
    <p>{{ opening.title }} {{ $ui('· 职位 #') }}{{ opening.openingId }} {{ $ui('· 轮次 #') }}{{ disposition?.periodId || opening.periodId }}</p>
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <template v-if="closing">
        <a-alert type="warning" :message="$ui('关闭后停止新收件、约面、拟稿和发放。原承诺仅限获派人员按原轮次续办。')" />
        <a-spin v-if="loading" />
        <a-alert v-else-if="!preview" type="error" :message="$ui('未能核实全部关联事项，不能关岗。')" />
        <template v-else>
          <a-alert v-if="preview.blockers.length" type="error" :message="$ui('暂不能关岗')" :description="preview.blockers.join('；')" />
          <p v-if="preview.disabledModules.length">{{ $ui('未启用 ·') }} {{ preview.disabledModules.map(code => disabled[code] || code).join('、') }}</p>
          <a-space wrap>
            <a-select v-model:value="kind" :options="kinds" allow-clear :placeholder="$ui('全部类别')" :aria-label="$ui('筛选关岗事项')" style="width: 135px" />
            {{ $ui('共') }} {{ items.length }} {{ $ui('项 · 待核对') }} {{ missing.length }} {{ $ui('项') }}
            <a-button v-if="missing.length" size="small" @click="jump">{{ $ui('定位待核对项') }}</a-button>
          </a-space>
          <div class="work">
            <div v-for="{ item, index, options } in visible" :key="index" class="row">
              <span>{{ index + 1 }}. {{ workKinds[item.objectType] }} #{{ item.objectId }} · {{ states[item.state] || item.state }}</span>
              <a-select v-if="options.length" v-model:value="choices[index].decision" :aria-label="$ui('处置方式 ') + (index + 1)"
                :options="options" :placeholder="$ui('选择处置方式')" @change="choices[index].resolutionRef = ''" />
              <a-tag v-else color="error">{{ $ui('无可用处置或缺少责任人') }}</a-tag>
              <a-input v-if="choices[index].decision === 'RESOLVED'" v-model:value="choices[index].resolutionRef"
                :aria-label="$ui('办结依据 ') + (index + 1)" :maxlength="120" :placeholder="$ui('办结依据短号')" />
            </div>
          </div>
          <a-pagination v-model:current="page" hide-on-single-page size="small" :total="filtered.length" :page-size="pageSize" :show-size-changer="false" />
        </template>
        <a-button v-if="!loading && !locked" type="link" @click="refresh">{{ $ui('重新预览并清空处置选择') }}</a-button>
      </template>
      <template v-else-if="disposition">
        <p>{{ workKinds[disposition.objectType] }} #{{ disposition.objectId }} {{ $ui('· 处置 #') }}{{ disposition.dispositionId }}</p>
        <a-alert v-if="action === 'reassignDisposition'" type="warning" :message="$ui('改派给本事项当前获权的接任分工')"
          :description="$ui('分工 #') + disposition.handlerAssignmentId + ' → #' + disposition.nextHandlerAssignmentId + $ui('。原分工不能继续办理。')" />
        <template v-else>
          <a-alert type="info" :message="$ui('先完成原业务的核实和办理。登记结案不会直接释放席位或撤销承诺。')" />
          <a-form-item :label="$ui('办结依据')" required>
            <a-input v-model:value="evidence" :aria-label="$ui('办结依据')" :aria-invalid="problem.includes('办结依据')" :maxlength="120" :placeholder="$ui('凭据短号，不填写网址或文件路径')" />
          </a-form-item>
        </template>
      </template>
      <a-alert v-else :type="blocked ? 'warning' : 'info'" :message="blocked ? $ui('暂无可承诺席位，不能重开。') : $ui('重开将新增开放轮次，重新核实负责人、席位和流程。')"
        :description="$ui('不恢复旧应聘、邀请或过期授权。原处置继续归属原轮次。')" />
      <a-form-item :label="$ui('办理原因')" required>
        <a-textarea v-model:value="reason" :aria-label="$ui('办理原因')" :aria-invalid="problem.includes('办理原因')" :rows="2" :maxlength="200" show-count :placeholder="$ui('请勿填写个人联系方式和薪资')" />
      </a-form-item>
    </a-form>
    <a-alert v-if="problem" v-focus-error="problem" role="alert" type="warning" :message="problem" />
  </a-modal>
</template>

<style scoped>
  .ant-alert, .ant-pagination { margin-bottom: 12px; }
  .work { margin: 12px 0; }
  .row { display: grid; grid-template-columns: 1fr minmax(200px, 45%); align-items: center; gap: 6px 12px; padding: 6px 0; }
  .row span { overflow-wrap: anywhere; }
  .row .ant-input { grid-column: 2; }
  @media (max-width: 600px) { .row { display: flex; flex-direction: column; align-items: stretch; } }
</style>
