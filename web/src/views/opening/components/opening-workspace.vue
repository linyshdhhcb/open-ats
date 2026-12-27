<script setup lang="ts">
  import { computed, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { Opening, OpeningReceipt } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { allowedDepartments, canReassign, withinReadScope } from '../opening-policy';
  import OpeningDialog from './opening-dialog.vue';
  import OpeningDetailDrawer from './opening-detail-drawer.vue';

  const props = defineProps<{ company: RecruitingCompany }>();
  const emit = defineEmits<{ denied: [] }>();
  const user = useUserStore();
  const readDepartments = computed(() => hasWebPermission('opening:query')
    ? allowedDepartments(props.company, user.employeeId, 'OPENING_READ') : []);
  const createDepartments = computed(() => hasWebPermission('opening:create')
    ? allowedDepartments(props.company, user.employeeId, 'OPENING_CREATE') : []);
  const options = computed(() => readDepartments.value.map(value => ({ label: props.company.departmentNames?.[value] || '部门 ' + value, value })));
  const readable = computed(() => !!readDepartments.value.length);
  const keyword = shallowRef('');
  const filters = shallowRef<{ keyword?: string; departmentId?: number; pageNum: number; pageSize: number }>({ pageNum: 1, pageSize: 10 });
  const query = computed(() => readable.value ? { companyId: props.company.companyId, ...filters.value } : null);
  const { data, loading, ready, capture, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const page = (await openingApi.queryPage(key)).data;
    if (!page.list.every(row => withinReadScope(props.company, user.employeeId, row))) throw new Error('职位范围已变更，请刷新');
    return page;
  });
  const detail = shallowRef<number>();
  const dialog = shallowRef<{ target?: Opening; current: () => boolean }>();
  const receipt = shallowRef<OpeningReceipt>();
  watch(query, () => { dialog.value = undefined; detail.value = undefined; }, { flush: 'sync' });

  function search() {
    filters.value = { ...filters.value, keyword: keyword.value.trim() || undefined, pageNum: 1 };
  }
  function selectDepartment(departmentId?: number) {
    filters.value = { ...filters.value, departmentId, pageNum: 1 };
  }
  function paginate(pageNum: number, pageSize: number) {
    filters.value = { ...filters.value, pageNum: pageSize === filters.value.pageSize ? pageNum : 1, pageSize };
  }
  function allowTransfer(row: Opening) {
    return readable.value && hasWebPermission('opening:reassign') && canReassign(props.company, user.employeeId, row);
  }
  function edit(target?: Opening) {
    const token = user.token;
    dialog.value = { target, current: target ? capture() : () => user.isCurrentSession(token) };
  }
  function canSubmit() {
    const state = dialog.value;
    return !!state && state.current() && (state.target ? allowTransfer(state.target) : createDepartments.value.length > 0);
  }
  function saved(result: OpeningReceipt) {
    if (!canSubmit()) return;
    if (!dialog.value?.target) receipt.value = result;
    message.success(dialog.value?.target ? '已改派负责人' : '职位已创建');
    dialog.value = undefined;
    if (readable.value) refresh();
  }
</script>

<template>
  <div class="ats-list-toolbar">
    <template v-if="readable">
      <a-input-search v-model:value="keyword" placeholder="搜索职位" aria-label="搜索职位" allow-clear
        class="keyword" :maxlength="100" @search="search" />
      <a-select :value="filters.departmentId" :options="options" class="department" allow-clear
        placeholder="全部部门" aria-label="筛选部门" @change="selectDepartment" />
    </template>
    <a-button v-if="createDepartments.length" type="primary" @click="edit()">
      <template #icon><PlusOutlined /></template>新建职位
    </a-button>
  </div>
  <a-alert v-if="receipt" class="receipt" type="success" show-icon closable @close="receipt = undefined"
    :message="'已创建职位 #' + receipt.openingId + '，共 ' + receipt.seatIds.length + ' 个名额'" />
  <a-alert v-if="!readable" type="info" show-icon message="当前分工仅可创建职位，查看职位需要单独授权。" />
  <a-result v-else-if="!ready && !loading" status="warning" title="职位列表加载失败">
    <template #extra><a-button @click="refresh">重新加载</a-button></template>
  </a-result>
  <template v-else>
    <a-table :data-source="data?.list ?? []" :loading="loading" row-key="openingId" :pagination="false"
      :locale="{ emptyText: '当前范围内暂无招聘职位' }" :scroll="{ x: 850 }">
      <a-table-column title="职位名称" key="title" :width="205">
        <template #default="{ record }">
          <a-button type="link" class="title" @click="detail = record.openingId">{{ record.title }}</a-button>
          <div class="muted">职位 #{{ record.openingId }} · {{ company.departmentNames?.[record.departmentId] || '部门 ' + record.departmentId }}</div>
        </template>
      </a-table-column>
      <a-table-column title="工作地" key="location" data-index="location" :ellipsis="true" />
      <a-table-column title="负责人" key="ownerEmployeeId" :width="130">
        <template #default="{ record }">{{ record.ownerEmployeeId === user.employeeId ? '本人' : '员工' }} #{{ record.ownerEmployeeId }}</template>
      </a-table-column>
      <a-table-column title="可用 / 总名额" key="availableCount" :width="130">
        <template #default="{ record }"><strong>{{ record.availableCount }}</strong> / {{ record.seatCount }}</template>
      </a-table-column>
      <a-table-column title="目标到岗日" key="targetDate" :width="135">
        <template #default="{ record }">{{ record.targetDate || '未指定' }}</template>
      </a-table-column>
      <a-table-column title="操作" key="actions" :width="135">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="detail = record.openingId">详情</a-button>
          <a-button v-if="allowTransfer(record)" type="link" size="small" @click="edit(record)">改派</a-button>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-if="ready" :current="filters.pageNum" :page-size="filters.pageSize" :total="data?.total"
      :show-total="(n: number) => '共 ' + n + ' 条'" show-size-changer class="pager" @change="paginate" />
  </template>
  <OpeningDetailDrawer v-if="detail && readable" :company="company" :opening-id="detail" @close="detail = undefined" @denied="emit('denied')" />
  <OpeningDialog v-if="dialog && canSubmit()" :company="company" :target="dialog.target" :departments="createDepartments"
    :can-submit="canSubmit" @saved="saved" @denied="emit('denied')" @close="dialog = undefined" />
</template>

<style scoped lang="less">
  .receipt { margin-bottom: 16px; }
  .keyword { width: 240px; max-width: 100%; }
  .department { width: 158px; }
  .title { font-weight: 600; white-space: normal; word-break: break-all; text-align: left; padding: 0; height: auto; max-width: 175px; }
  .muted { font-size: 12px; margin-top: 3px; opacity: .7; }
  .pager { text-align: right; margin-top: 16px; }
</style>
