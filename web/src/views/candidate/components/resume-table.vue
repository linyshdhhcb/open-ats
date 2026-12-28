<script setup lang="ts">
  import { Popconfirm } from 'ant-design-vue';
  import { computed, shallowRef, watch } from 'vue';
  import { displayStage, receiptText } from '/@/utils/application-stage-utils';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { ApplicationReceipt, ResumeSummary } from '/@/types/application/application-types';
  import type { Opening } from '/@/types/opening/opening-types';
  import type { ResumeAccess } from '../resume-policy';
  import RegistrationDialog from './registration-dialog.vue';
  import ResumeDetail from './resume-detail.vue';

  const props = defineProps<{ opening: Opening; access: ResumeAccess }>();
  const emit = defineEmits<{ denied: [] }>();
  const pageNum = shallowRef(1);
  const key = computed(() => props.access.read ? { openingId: props.opening.openingId, pageNum: pageNum.value, pageSize: 10 } : null);
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value, async body => {
    const result = (await applicationApi.resumes(body)).data;
    if (result.list.some(item => item.openingId !== body.openingId)) throw new Error('应聘范围已变更');
    return result;
  });
  const pending = useAuthorizedQuery(() => props.access.contact && props.access.register && props.access.read
    ? props.opening.openingId : null, async id => (await applicationApi.intakeQueue(id)).data);
  async function resolve(accessId: number, accept: boolean) {
    await applicationApi.resolveIntake({ openingId: props.opening.openingId, accessId, accept });
    pending.refresh();
    refresh();
  }
  const detail = shallowRef<number>();
  const dialog = shallowRef<{ previous?: ResumeSummary }>();
  const receipt = shallowRef<ApplicationReceipt>();
  watch([key, () => props.access], () => {
    detail.value = undefined;
    dialog.value = undefined;
  }, { flush: 'sync' });

  function stageName(row: ResumeSummary) {
    return displayStage(row) + ' · v' + row.flowVersion + (row.paused ? ' · 暂停中' : '');
  }

  function saved(result: ApplicationReceipt) {
    receipt.value = result;
    dialog.value = undefined;
    if (pageNum.value === 1) refresh();
    else pageNum.value = 1;
  }
</script>

<template>
  <section>
    <header>
      <h3>{{ opening.title }} · #{{ opening.openingId }}</h3>
      <a-tag v-if="opening.intakeStatus !== 'ACCEPTING'">已停止接收新投递</a-tag>
      <a-tag>{{ opening.flowName }} · v{{ opening.flowVersion }}</a-tag>
      <a-button v-if="access.register" type="primary" @click="dialog = {}">
        <template #icon><PlusOutlined /></template>手录应聘
      </a-button>
    </header>
    <section v-if="pending.data.value?.length && pending.ready.value">
      <h4>官网待核实 · 请先线下核实本人意向，确认是否属于同一次申请</h4>
      <p v-for="row in pending.data.value" :key="row.accessId">
        {{ row.status === 'REVIEW' ? '疑似重复' : '待分配' }} · {{ row.name }} · {{ row.email }} · {{ new Date(row.submittedAt).toLocaleString() }}
        <Popconfirm title="确认本人独立申请并新建应聘？" @confirm="resolve(row.accessId, true)">
          <a-button type="link">独立受理</a-button>
        </Popconfirm>
        <Popconfirm v-if="row.status === 'REVIEW'" title="确认是同一次申请，不再新增应聘？" @confirm="resolve(row.accessId, false)">
          <a-button type="link">确认重复</a-button>
        </Popconfirm>
      </p>
    </section>
    <a-alert v-if="receipt" type="success" show-icon closable class="notice" @close="receipt = undefined"
      :message="receiptText(receipt, true)" />
    <a-alert v-if="!access.read" type="info" show-icon message="当前分工仅可登记，查看应聘和简历需要单独授权。" />
    <a-result v-else-if="!ready && !loading" status="warning" title="无法加载本岗简历">
      <template #extra><a-button @click="refresh">重新加载</a-button></template>
    </a-result>
    <template v-else>
      <a-table row-key="applicationId" :data-source="data?.list ?? []" :loading="loading" :pagination="false"
        :locale="{ emptyText: '本职位暂无应聘' }" :scroll="{ x: 680 }">
        <a-table-column title="候选人" key="name" :width="160">
          <template #default="{ record }">
            <strong>{{ record.name }}</strong>
            <div class="muted">应聘 #{{ record.applicationId }} · 简历 v{{ record.resumeVersion }}</div>
          </template>
        </a-table-column>
        <a-table-column title="来源" key="sourceName" data-index="sourceName" />
        <a-table-column title="投递日期" key="appliedDate" data-index="appliedDate" :width="130" />
        <a-table-column title="阶段" key="stage" :width="90">
          <template #default="{ record }">
            <a-tag :color="record.stage === 'INTERVIEW' ? 'cyan' : 'processing'">{{ stageName(record) }}</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" key="actions" :width="155">
          <template #default="{ record }">
            <a-button type="link" size="small" @click="detail = record.applicationId">详情</a-button>
            <a-button v-if="access.reuse" type="link" size="small" @click="dialog = { previous: record }">复用档案</a-button>
          </template>
        </a-table-column>
      </a-table>
      <a-pagination v-if="ready" v-model:current="pageNum" :page-size="10" :show-size-changer="false" :total="data?.total"
        :show-total="(n: number) => '共 ' + n + ' 份'" class="pager" />
    </template>
    <ResumeDetail v-if="detail && ready && access.read" :opening-id="opening.openingId" :application-id="detail"
      :contact="access.contact" @close="detail = undefined" @denied="emit('denied')" />
    <RegistrationDialog v-if="dialog && access.register && (!dialog.previous || access.reuse)"
      :opening="opening" :previous="dialog.previous" :access="access" @saved="saved" @denied="emit('denied')" @close="dialog = undefined" />
  </section>
</template>

<style scoped lang="less">
  header { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; justify-content: space-between; margin-bottom: 16px; }
  h3 { margin: 0; font-size: 17px; color: inherit; font-weight: 600; overflow-wrap: anywhere; }
  strong { overflow-wrap: anywhere; }
  .notice { margin-bottom: 16px; }
  .muted { font-size: 12px; opacity: .7; margin-top: 4px; }
  .pager { margin-top: 16px; text-align: right; }
</style>
