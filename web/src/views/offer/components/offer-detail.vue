<script setup lang="ts">
  import { computed, shallowRef, watch } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { message } from 'ant-design-vue';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { OfferIssue } from '/@/types/offer/offer-types';
  import { canIssue, issueBody, quote, type OfferAccess } from '../offer-policy';

  const props = defineProps<{ id: number; access: OfferAccess }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, ready, loading, refresh, capture } = useAuthorizedQuery(() => props.access.read ? props.id : null,
    async id => (await offerApi.detail(id)).data);
  watch(loading, () => {
    if (!loading.value && !ready.value) emit('denied');
  });
  const confirming = shallowRef<OfferIssue>();
  const sending = shallowRef(false);
  const uncertain = shallowRef(false);
  const allowed = computed(() => hasWebPermission('offer:issue') && ready.value &&
    data.value?.offerId === props.id && canIssue(props.access, data.value));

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
      message.success('已发放，名额已占用。请另行线下交付。');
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
      message.warning('发放未完成，正在刷新。请核对名额、应聘状态、条款及免审规则。');
    } finally {
      sending.value = false;
    }
    confirming.value = undefined;
    uncertain.value = false;
    refresh();
  }
</script>

<template>
  <a-drawer open title="录用单详情" width="min(520px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <template v-else-if="ready && data && data.offerId === id">
      <a-alert v-if="data.status === 'DRAFT' && data.termsChanged" type="warning" show-icon message="职位条款已变化，请重新确认。下方保留拟稿时的条款。" />
      <a-descriptions bordered :column="1" size="small" :title="'录用单 #' + id">
        <a-descriptions-item label="职位">{{ data.title }} · #{{ data.openingId }}</a-descriptions-item>
        <a-descriptions-item label="部门">{{ data.departmentName }}</a-descriptions-item>
        <a-descriptions-item label="工作地">{{ data.location }}</a-descriptions-item>
        <a-descriptions-item label="应聘编号">{{ data.applicationId }}</a-descriptions-item>
        <a-descriptions-item label="名额">{{ data.seatNo }} · #{{ data.seatId }}</a-descriptions-item>
        <a-descriptions-item label="报价">{{ quote(access, data) }}</a-descriptions-item>
        <a-descriptions-item label="约定入职日">{{ data.agreedDate || '未约定' }}</a-descriptions-item>
        <a-descriptions-item label="版本">内容 v{{ data.contentVersion }} · 记录 v{{ data.version }}</a-descriptions-item>
        <a-descriptions-item :label="data.status === 'ISSUED' ? '发放时免审规则' : '免审预览'">
          {{ data.status === 'ISSUED' || data.ruleMatched ? '匹配规则' : '未匹配' }}
          <span v-if="data.ruleVersion"> · {{ data.ruleVersion }}</span>
        </a-descriptions-item>
        <template v-if="data.status === 'ISSUED'">
          <a-descriptions-item label="占用轮次">#{{ data.occupationId }}</a-descriptions-item>
          <a-descriptions-item v-if="data.issuedAt" label="发放时间">{{ displayTime(data.issuedAt) }}（北京）</a-descriptions-item>
        </template>
      </a-descriptions>
      <a-alert v-if="data.status === 'ISSUED'" type="success" show-icon message="已发放"
        description="名额已占用，应聘待回应。线下交付和本人答复需另行核实。" />
      <template v-else>
        <p>此草稿尚未发放，不占用名额。</p>
        <a-button v-if="allowed" type="primary" @click="confirming = issueBody(access, data, requestId())">发放录用单</a-button>
        <p v-else-if="access.issue && hasWebPermission('offer:issue')">暂不可发放，请核对名额、应聘阶段及免审条件。</p>
      </template>
      <a-modal v-if="confirming && allowed" open title="确认发放录用单" :mask-closable="false" :keyboard="!sending"
        :closable="!sending" :confirm-loading="sending" :cancel-button-props="{ disabled: sending }"
        :ok-text="uncertain ? '按原请求核实' : '确认发放'" :cancel-text="uncertain ? '刷新详情' : '取消'" @ok="issue" @cancel="cancel">
        <p>录用单 #{{ id }} · 内容 v{{ confirming.contentVersion }} · 免审规则 {{ confirming.ruleVersion }}</p>
        <p>确认后，应聘 #{{ data.applicationId }} 将占用「{{ data.title }}」的名额 #{{ data.seatId }}，进入待回应阶段。</p>
        <p>系统不会发送通知。请核实发放成功后再线下交付。</p>
        <a-alert v-if="uncertain" type="warning" show-icon message="发放结果未知，请先核实，暂勿交付。"
          description="按原请求核实会重提同一请求，若先前未生效，本次可能完成发放。" />
      </a-modal>
    </template>
    <a-result v-else status="warning" title="暂时无法读取录用单">
      <template #extra><a-button @click="refresh">重试</a-button></template>
    </a-result>
  </a-drawer>
</template>

<style scoped lang="less">
  .ant-alert { margin-bottom: 16px; }
  .ant-descriptions { margin-bottom: 16px; }
  p { margin: 16px 0 0; opacity: .75; }
</style>
