<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef } from 'vue';
  import HandoffPanel from './handoff-panel.vue';
  import JoiningPanel from './joining-panel.vue';
  import DispatchActions from './dispatch-actions.vue';
  import ReviewSubmit from './review-submit.vue';
  import OfferVersions from './offer-versions.vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { message } from 'ant-design-vue';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { OfferIssue, WorkAction } from '/@/types/offer/offer-types';
  import { canIssue, issueBody, quote, type OfferAccess } from '../offer-policy';
  import { actionLabels, offerLabels, permitted, statusLabels } from '../work-policy';
  import WorkDialog from './work-dialog.vue';

  const props = defineProps<{ id: number; access: OfferAccess }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, ready, loading, refresh, capture } = useAuthorizedQuery(() => props.access.read ? props.id : null,
    async id => (await offerApi.detail(id)).data, () => emit('denied'));
  const confirming = shallowRef<OfferIssue>();
  const sending = shallowRef(false);
  const uncertain = shallowRef(false);
  const allowed = computed(() => hasWebPermission('offer:issue') && ready.value &&
    data.value?.offerId === props.id && canIssue(props.access, data.value));

  const action = shallowRef<WorkAction>();
  const actions = computed(() => {
    const row = data.value;
    if (!row || !ready.value || row.offerId !== props.id) return [];
    return (Object.keys(actionLabels) as WorkAction[]).filter(code =>
      hasWebPermission('offer:' + code) && permitted(code, props.access, row));
  });
  function reload() {
    action.value = undefined;
    refresh();
  }

  function cancel() {
    if (sending.value) return;
    confirming.value = undefined;
    if (uncertain.value) refresh();
    uncertain.value = false;
  }

  async function issue() {
    const body = confirming.value;
    if (!body || !allowed.value || sending.value) return;
    const current = capture();
    sending.value = true;
    try {
      const receipt = (await offerApi.issue(body)).data;
      if (!current()) return;
      if (receipt.offerId !== props.id || receipt.contentVersion !== body.contentVersion || !receipt.occupationId) {
        uncertain.value = true;
        return;
      }
      message.success(ui('已发放并占用名额，请通知候选人。'));
    } catch (error) {
      if (!current()) return;
      if (!error || typeof error !== 'object' || !('data' in error) || !error.data || typeof error.data !== 'object' ||
          !('code' in error.data) || typeof error.data.code !== 'number') {
        uncertain.value = true;
        return;
      }
      if (error.data.code === 30005) {
        emit('denied');
        return;
      }
      message.warning(ui('发放未完成，正在刷新。请核对名额、应聘状态、条款及免审规则。'));
    } finally {
      sending.value = false;
    }
    confirming.value = undefined;
    uncertain.value = false;
    refresh();
  }
</script>

<template>
  <a-drawer open :title="$ui('录用单详情')" width="min(520px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <template v-else-if="ready && data && data.offerId === id">
      <a-alert v-if="data.status === 'DRAFT' && data.termsChanged" type="warning" show-icon :message="$ui('职位条款已变化，请重新确认。下方保留拟稿时的条款。')" />
      <a-descriptions bordered :column="1" size="small" :title="$ui('录用单 #') + id">
        <a-descriptions-item :label="$ui('职位')">{{ data.title }} · #{{ data.openingId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('部门')">{{ data.departmentName }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('工作地')">{{ data.location }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('应聘编号')">{{ data.applicationId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('拟稿时阶段')">{{ $ui('流程 v') }}{{ data.flowVersion }} {{ $ui('· 访问 #') }}{{ data.visitId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('名额')">{{ data.seatNo }} · #{{ data.seatId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('报价')">{{ quote(access, data, $ui) }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('约定入职日')">{{ data.agreedDate || $ui('未约定') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('版本')">{{ $ui('内容 v') }}{{ data.contentVersion }} {{ $ui('· 记录 v') }}{{ data.version }}</a-descriptions-item>
        <a-descriptions-item :label="data.status !== 'DRAFT' ? $ui('发放时审批规则') : $ui('审批规则')">
          {{ data.status !== 'DRAFT' || data.ruleMatched ? $ui('匹配规则') : $ui('未匹配') }}
          <span v-if="data.ruleVersion"> · {{ data.ruleVersion }}</span>
        </a-descriptions-item>
        <template v-if="data.status !== 'DRAFT'">
          <a-descriptions-item :label="$ui('占用轮次')">#{{ data.occupationId }}</a-descriptions-item>
          <a-descriptions-item v-if="data.issuedAt" :label="$ui('发放时间')">{{ displayTime(data.issuedAt) }}{{ $ui('（北京）') }}</a-descriptions-item>
        </template>
        <template v-if="data.workStatus">
          <a-descriptions-item :label="$ui('办理状态')">{{ $ui(offerLabels[data.status]) }} · {{ $ui(statusLabels[data.workStatus]) }}</a-descriptions-item>
          <a-descriptions-item v-if="data.respondedAt" :label="$ui('本人答复时间')">{{ displayTime(data.respondedAt) }}{{ $ui('（北京）') }}</a-descriptions-item>
          <a-descriptions-item v-if="data.handlerEmployeeId" :label="$ui('经办人')">{{ $ui('员工 #') }}{{ data.handlerEmployeeId }}</a-descriptions-item>
          <a-descriptions-item v-if="data.onboardingId" :label="$ui('计划入职日')">{{ data.plannedDate || $ui('未约定') }}</a-descriptions-item>
          <a-descriptions-item v-if="data.actualDate" :label="$ui('实际到岗日')">{{ data.actualDate }}</a-descriptions-item>
          <a-descriptions-item v-if="data.verifiedAt" :label="$ui('核实时间')">{{ displayTime(data.verifiedAt) }}{{ $ui('（北京）') }}</a-descriptions-item>
        </template>
      </a-descriptions>
      <OfferVersions :key="data.version" :row="data" :company="access.companyId"
        :writable="access.create && hasWebPermission('offer:create')" @reload="reload" @denied="emit('denied')" />
      <a-alert v-if="data.withdrawalPending" type="warning" :message="$ui('本人撤回待核实，名额仍占用')"
        :description="data.status === 'ISSUED' ? $ui('不得接受。可据实登记拒绝，核实撤销后再释放名额。') : $ui('已接受后不得确认到岗，需另行核实原承诺。')" />
      <a-alert v-else-if="data.status === 'ISSUED' && data.dispatchState === 'LIVE'" type="success" show-icon :message="$ui('已发放')"
        :description="$ui('名额已占用。候选人可登录本人自助答复，线下答复请核实后代录。')" />
      <a-alert v-else-if="data.status === 'REJECTED' && data.workStatus === 'PENDING_RELEASE'" type="warning" show-icon :message="$ui('已拒绝，名额仍被占用。请核实撤销结果后释放。')" />
      <a-alert v-else-if="data.workStatus === 'PENDING_ARRIVAL'" type="info" show-icon :message="$ui('待入职。实际到岗后请核实日期，计划日不会自动填补名额。')" />
      <template v-else-if="data.status === 'DRAFT'">
        <p>{{ $ui('此草稿尚未发放，不占用名额。') }}</p>
        <a-alert v-if="!data.currentVisit" type="warning" :message="$ui('原阶段访问或应聘版本已失效')"
          :description="$ui('此草稿仅供查阅。如需发放，请从当前可拟稿的应聘重新建稿。')" />
        <a-button v-else-if="allowed" type="primary" @click="confirming = issueBody(access, data, requestId())">{{ $ui('发放录用单') }}</a-button>
        <ReviewSubmit v-else-if="data.status === 'DRAFT' && data.currentVisit && access.issue && hasWebPermission('offer:issue')"
          :key="data.version" :row="data" @reload="reload" />
      </template>
      <JoiningPanel v-if="data.joining && data.canConfirmArrival && hasWebPermission('offer:confirmArrival')"
        :key="data.version" :plan="data.joining" :reason-text="data.delayReason" @reload="reload" />
      <HandoffPanel v-if="data.joining && data.canConfirmArrival && hasWebPermission('offer:confirmArrival')"
        :key="'file-' + data.version" :row="data" :company="access.companyId" @reload="reload" />
      <DispatchActions v-if="data.issueSeq && (data.status === 'ISSUED' || data.dispatchState === 'ABANDONED')"  :key="data.offerId + '-' + data.version"
        :row="data" :company="access.companyId" @reload="reload" />
      <a-space v-if="actions.length" wrap>
        <a-button v-for="code in actions" :key="code" :type="code === 'reassign' ? 'default' : 'primary'"
          @click="action = code">{{ $ui(actionLabels[code]) }}</a-button>
      </a-space>
      <WorkDialog v-if="action && actions.includes(action)" :row="data" :access="access" :action="action" :current="capture()"
        @close="action = undefined" @refresh="reload" @list="emit('close')" @denied="emit('denied')" />
      <a-modal v-if="confirming && allowed" open :title="$ui('确认发放录用单')" :mask-closable="false" :keyboard="!sending"
        :closable="!sending" :confirm-loading="sending" :cancel-button-props="{ disabled: sending }"
        :ok-text="$ui(uncertain ? '按原请求核实' : '确认发放')" :cancel-text="$ui(uncertain ? '刷新详情' : '取消')" @ok="issue" @cancel="cancel">
        <p>{{ $ui('录用单 #') }}{{ id }} {{ $ui('· 内容 v') }}{{ confirming.contentVersion }} {{ $ui('· 审批规则') }} {{ confirming.ruleVersion }}</p>
        <p>{{ $ui('流程 v') }}{{ data.flowVersion }} {{ $ui('· 拟稿访问 #') }}{{ data.visitId }}</p>
        <p>{{ $ui('确认后，应聘 #') }}{{ data.applicationId }} {{ $ui('将占用「') }}{{ data.title }}{{ $ui('」的名额 #') }}{{ data.seatId }}{{ $ui('，进入待回应阶段。') }}</p>
        <p>{{ $ui('系统不会自动发送通知。发放后，已开通本人自助的候选人可在线查看并答复，其他候选人请线下交付。') }}</p>
        <a-alert v-if="uncertain" type="warning" show-icon :message="$ui('发放结果未知，请先核实，暂勿交付。')"
          :description="$ui('按原请求核实会重提同一请求，若先前未生效，本次可能完成发放。')" />
      </a-modal>
    </template>
    <a-result v-else status="warning" :title="$ui('暂时无法读取录用单')">
      <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
    </a-result>
  </a-drawer>
</template>

<style scoped lang="less">
  .ant-alert { margin-bottom: 16px; }
  .ant-descriptions { margin-bottom: 16px; }
  p { margin: 16px 0 0; opacity: .75; }
</style>
