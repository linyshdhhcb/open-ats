<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { positiveId } from '/@/utils/recruiting-id-utils';
  import type { Offer, OfferReceipt, WorkStatus } from '/@/types/offer/offer-types';
  import { quote, type OfferAccess } from '../offer-policy';
  import { offerLabels, statusLabels } from '../work-policy';
  import DraftDialog from './draft-dialog.vue';
  import OfferDetail from './offer-detail.vue';

  const props = defineProps<{ companyId: number; access: OfferAccess; read: boolean; create: boolean; detail: boolean }>();
  const emit = defineEmits<{ denied: [] }>();
  const page = shallowRef(1);
  const filter = shallowRef('');
  const openingId = shallowRef<number>();
  const offerLabel = (row: Offer) => offerLabels[row.status];
  const workLabel = (row: Offer) => row.workStatus && statusLabels[row.workStatus];
  const workStatus = shallowRef<WorkStatus>();
  const statuses = Object.entries(statusLabels).map(([value, label]) => ({ value, label }));
  const creating = shallowRef(false);
  const offerId = shallowRef<number>();
  const key = computed(() => props.read && props.access.read
    ? { companyId: props.companyId, pageNum: page.value, pageSize: 10, openingId: openingId.value, workStatus: workStatus.value } : null);
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value, async body =>
    (await offerApi.queryPage(body)).data
  );
  function search() {
    const id = positiveId(filter.value);
    if (filter.value.trim() && !id) return message.warning('请填写有效的职位编号');
    if (page.value === 1 && openingId.value === id) refresh();
    else {
      page.value = 1;
      openingId.value = id;
    }
  }
  function saved(receipt: OfferReceipt) {
    creating.value = false;
    message.success('录用草稿 #' + receipt.offerId + ' 已保存，内容版本 v' + receipt.contentVersion);
    workStatus.value = undefined;
    filter.value = '';
    search();
  }
</script>

<template>
  <div class="ats-list-toolbar">
    <a-input-search class="keyword" v-if="read" v-model:value="filter" placeholder="按职位编号筛选" allow-clear @search="search" />
    <a-select v-if="read" v-model:value="workStatus" allow-clear aria-label="办理状态" placeholder="全部办理状态"
      :options="statuses" class="status-filter" @change="page = 1" />
    <a-button v-if="create" type="primary" @click="creating = true">
      <template #icon><PlusOutlined /></template>新建草稿
    </a-button>
  </div>
  <a-alert v-if="!read" show-icon message="查看录用列表需要单独授权。" />
  <a-result v-else-if="!ready && !loading" status="warning" title="录用列表加载失败">
    <template #extra><a-button @click="refresh">重试</a-button></template>
  </a-result>
  <template v-else>
    <a-table row-key="offerId" :pagination="false" :loading="loading" :data-source="data?.list ?? []" :scroll="{ x: 1140 }">
      <a-table-column title="录用单" key="offerId" :width="115">
        <template #default="{ record }">
          <strong>#{{ record.offerId }}</strong>
          <div>{{ offerLabel(record) }} v{{ record.contentVersion }}</div>
        </template>
      </a-table-column>
      <a-table-column title="办理状态" key="workStatus" :width="135">
        <template #default="{ record }">
          <a-tag v-if="record.withdrawalPending" color="warning">撤回待核实</a-tag>
          <a-tag v-if="record.workStatus" :color="record.workStatus.startsWith('PENDING_') ? 'processing' : 'default'">
            {{ workLabel(record) }}
          </a-tag>
          <a-tag v-else-if="record.status === 'DRAFT' && !record.currentVisit" color="warning">旧稿失效</a-tag>
          <span v-else>{{ record.status === 'ISSUED' ? '待回应' : '—' }}</span>
        </template>
      </a-table-column>
      <a-table-column title="职位与名额" key="opening">
        <template #default="{ record }">
          <strong>{{ record.title }} · #{{ record.openingId }}</strong>
          <div>{{ record.departmentName }} · {{ record.location }} · 名额 {{ record.seatNo }}</div>
        </template>
      </a-table-column>
      <a-table-column title="应聘与拟稿访问" key="applicationId" :width="155">
        <template #default="{ record }">
          <div>应聘 #{{ record.applicationId }}</div>
          <small>流程 v{{ record.flowVersion }} · 访问 #{{ record.visitId }}</small>
        </template>
      </a-table-column>
      <a-table-column title="报价" key="quote">
        <template #default="{ record }">{{ offerId ? '—' : quote(access, record) }}</template>
      </a-table-column>
      <a-table-column title="约定入职日" key="agreedDate">
        <template #default="{ record }">{{ record.agreedDate || '未约定' }}</template>
      </a-table-column>
      <a-table-column title="免审规则" key="rule">
        <template #default="{ record }">
          <a-tag v-if="record.status !== 'DRAFT'" color="success">{{ record.ruleVersion }}</a-tag>
          <a-tag v-else-if="record.termsChanged" color="warning">条款待核对</a-tag>
          <a-tag v-else-if="record.ruleMatched" color="processing">匹配规则</a-tag>
          <a-tag v-else>未匹配</a-tag>
        </template>
      </a-table-column>
      <a-table-column v-if="detail" title="操作" key="action" :width="100">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="offerId = record.offerId">查看详情</a-button>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-if="ready" v-model:current="page" :total="data?.total" :page-size="10" :show-size-changer="false"
      :show-total="(n: number) => '共 ' + n + ' 份'" class="pager" />
  </template>
  <DraftDialog v-if="creating && create" :access="access" :company-id="companyId" @close="creating = false"
    @saved="saved" @denied="emit('denied')" />
  <OfferDetail v-if="offerId && read && detail && ready" :id="offerId" :access="access"
    @close="offerId = undefined; refresh()" @denied="emit('denied')" />
</template>

<style scoped lang="less">
  .keyword { width: 240px; }
  .status-filter { width: 160px; }
  .pager { margin-top: 16px; text-align: right; }
  strong { overflow-wrap: anywhere; }
</style>
