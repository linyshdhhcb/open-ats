<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import type { Opening, IntakeStatus, OpeningCommand, OpeningReceipt } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { balanced, pendingNotice, allowedDepartments, canChange, commandLabels, intakeLabels, withinReadScope } from '../opening-policy';
  import OpeningDialog from './opening-dialog.vue';
  import OpeningDetailDrawer from './opening-detail-drawer.vue';

  const props = defineProps<{ company: RecruitingCompany }>();
  const emit = defineEmits<{ denied: [] }>();
  const user = useUserStore();
  const readDepartments = computed(() => hasWebPermission('opening:query')
    ? allowedDepartments(props.company, user.employeeId, 'OPENING_READ') : []);
  const createDepartments = computed(() => hasWebPermission('opening:create')
    ? allowedDepartments(props.company, user.employeeId, 'OPENING_CREATE') : []);
  const options = computed(() => readDepartments.value.map(value => ({ label: props.company.departmentNames?.[value] || ui('部门 ') + value, value })));
  const readable = computed(() => !!readDepartments.value.length);
  const keyword = shallowRef('');
  const commands = Object.keys(commandLabels) as OpeningCommand[];
  const intakeOptions = computed(() => Object.entries(intakeLabels).map(([value, label]) => ({ value, label: ui(label) })));
  const filters = shallowRef<{ intakeStatus?: IntakeStatus; confidential?: boolean; ownerEmployeeId?: number; keyword?: string; departmentId?: number; pageNum: number; pageSize: number }>({ pageNum: 1, pageSize: 10 });
  const query = computed(() => readable.value ? { companyId: props.company.companyId, ...filters.value } : null);
  const { data, loading, ready, capture, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const page = (await openingApi.queryPage(key)).data;
    if (!page.list.every(row => withinReadScope(props.company, user.employeeId, row))) throw new Error('职位范围已变更，请刷新');
    return page;
  });
  const ownerKeyword = shallowRef('');
  const ownerQuery = computed(() => {
    const id = Number(ownerKeyword.value);
    return query.value && /^\d+$/.test(ownerKeyword.value) && Number.isSafeInteger(id) && id > 0
      ? { ...query.value, ownerEmployeeId: id, pageNum: 1, pageSize: 1 } : null;
  });
  const ownerMatch = useAuthorizedQuery(() => ownerQuery.value, async key => {
    const rows = (await openingApi.queryPage(key)).data.list;
    return rows.filter(row => row.ownerEmployeeId === key.ownerEmployeeId && withinReadScope(props.company, user.employeeId, row));
  });
  const owners = computed(() => [...new Set((ownerQuery.value ? ownerMatch.data.value ?? [] : data.value?.list ?? []).map(row => row.ownerEmployeeId)
    .concat(filters.value.ownerEmployeeId ? [filters.value.ownerEmployeeId] : []))]
    .map(value => ({ value, label: ui(user.employeeId === value ? '本人' : '员工') + ' #' + value })));
  const detail = shallowRef<number>();
  const dialog = shallowRef<{ command?: OpeningCommand; target?: Opening; current: () => boolean }>();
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
  function allowed(row: Opening, command: OpeningCommand) {
    const preview = command === 'setConfidentiality' || command === 'reassign';
    return readable.value && hasWebPermission('opening:' + command) && (!preview || hasWebPermission('opening:changePreview')) &&
      canChange(props.company, user.employeeId, row, command);
  }
  function edit(target?: Opening, command?: OpeningCommand) {
    const token = user.token;
    dialog.value = { target, command, current: target ? capture() : () => user.isCurrentSession(token) };
  }
  function canSubmit() {
    const state = dialog.value;
    return !!state && state.current() && (state.target ? !!state.command && allowed(state.target, state.command) : createDepartments.value.length > 0);
  }
  function saved(result: OpeningReceipt) {
    if (!canSubmit()) return;
    if (!dialog.value?.target) receipt.value = result;
    message.success(dialog.value?.command ? commandLabels[dialog.value.command] + '成功' : '职位已创建');
    dialog.value = undefined;
    if (readable.value) refresh();
  }
</script>

<template>
  <div class="ats-list-toolbar">
    <template v-if="readable">
      <a-input-search v-model:value="keyword" :placeholder="$ui('搜索职位')" :aria-label="$ui('搜索职位')" allow-clear
        class="keyword" :maxlength="100" @search="search" />
      <a-select :value="filters.departmentId" :options="options" class="department" allow-clear
        :placeholder="$ui('全部部门')" :aria-label="$ui('筛选部门')" @change="selectDepartment" />
      <a-select :value="filters.ownerEmployeeId" :options="owners" class="department" allow-clear show-search option-filter-prop="label"
        :placeholder="$ui('负责人编号')" :loading="ownerMatch.loading.value" @search="(text: string) => ownerKeyword = text.trim()"
        @blur="ownerKeyword = ''" :aria-label="$ui('筛选负责人')" @change="(ownerEmployeeId?: number) => filters = { ...filters, ownerEmployeeId, pageNum: 1 }" />
      <a-select :value="filters.intakeStatus" :options="intakeOptions" class="department" allow-clear
        :placeholder="$ui('全部收件状态')" :aria-label="$ui('筛选收件状态')" @change="(intakeStatus?: IntakeStatus) => filters = { ...filters, intakeStatus, pageNum: 1 }" />
      <a-select :value="filters.confidential == null ? undefined : Number(filters.confidential)" class="department" allow-clear
        :options="[{ label: $ui('普通职位'), value: 0 }, { label: $ui('保密职位'), value: 1 }]" :placeholder="$ui('全部保密范围')" :aria-label="$ui('筛选保密范围')"
        @change="(v?: number) => filters = { ...filters, confidential: v == null ? undefined : v === 1, pageNum: 1 }" />
    </template>
    <a-button v-if="createDepartments.length" type="primary" @click="edit()">
      <template #icon><PlusOutlined /></template>{{ $ui('新建职位') }}
    </a-button>
  </div>
  <a-alert v-if="receipt" class="receipt" type="success" show-icon closable @close="receipt = undefined"
    :message="$ui('已创建职位 #') + receipt.openingId + $ui('，共 ') + receipt.seatIds.length + $ui(' 个名额')" />
  <a-alert v-if="!readable" type="info" show-icon :message="$ui('当前分工仅可创建职位，查看职位需要单独授权。')" />
  <a-result v-else-if="!ready && !loading" status="warning" :title="$ui('职位列表加载失败')">
    <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
  </a-result>
  <template v-else>
    <a-table :data-source="data?.list ?? []" :loading="loading" row-key="openingId" :pagination="false"
      :locale="{ emptyText: '当前范围内暂无招聘职位' }" :scroll="{ x: 1270 }">
      <a-table-column :title="$ui('职位名称')" key="title" :width="205">
        <template #default="{ record }">
          <a-button type="link" class="title" @click="detail = record.openingId">{{ record.title }}</a-button>
          <div class="muted"><a-tag v-if="record.confidential" color="gold">{{ $ui('保密') }}</a-tag>{{ $ui('职位 #') }}{{ record.openingId }} · {{ company.departmentNames?.[record.departmentId] || $ui('部门 ') + record.departmentId }}</div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('工作地')" key="location" data-index="location" :ellipsis="true" />
      <a-table-column :title="$ui('负责人')" key="ownerEmployeeId" :width="130">
        <template #default="{ record }">{{ record.ownerEmployeeId === user.employeeId ? $ui('本人') : $ui('员工') }} #{{ record.ownerEmployeeId }}</template>
      </a-table-column>
      <a-table-column :title="$ui('收件状态')" key="intake" :width="104">
        <template #default="{ record }">{{ $ui(intakeLabels[record.intakeStatus as IntakeStatus]) || $ui('待核实') }}
          <div class="muted">{{ $ui('流程 v') }}{{ record.flowVersion }}</div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('可承诺 / 有效席')" key="availableCount" :width="155">
        <template #default="{ record }">
          <strong>{{ record.availableCount }}</strong> / {{ record.effectiveCount }}
          <div class="muted">{{ $ui('已冻结') }} {{ record.frozenCount }}</div>
          <a-tag v-if="!balanced(record)" color="warning">{{ $ui('待核实') }}</a-tag>
          <a-tag v-else-if="pendingNotice(record)" color="processing">{{ $ui('满额待处理') }}</a-tag>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('席位状态')" key="groups" :width="228">
        <template #default="{ record }">
          <div>{{ $ui('空闲') }} {{ record.idleCount }} {{ $ui('· 待答复') }} {{ record.waitingResponseCount }} {{ $ui('· 待入职') }} {{ record.pendingArrivalCount }}</div>
          <div>{{ $ui('待释放或异常') }} {{ record.pendingReleaseCount }} {{ $ui('· 已到岗') }} {{ record.arrivedCount }}</div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('目标到岗日')" key="targetDate" :width="135">
        <template #default="{ record }">{{ record.targetDate || $ui('未指定') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('操作')" key="actions" :width="212">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="detail = record.openingId">{{ $ui('详情') }}</a-button>
          <template v-for="command in commands" :key="command">
            <a-button v-if="allowed(record, command)" type="link" size="small" @click="edit(record, command)">
              {{ command === 'setConfidentiality' ? (record.confidential ? $ui('取消保密') : $ui('设为保密')) : $ui(commandLabels[command]) }}
            </a-button>
          </template>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-if="ready" :current="filters.pageNum" :page-size="filters.pageSize" :total="data?.total"
      :show-total="(n: number) => $t('list.total', { count: n })" show-size-changer class="pager" @change="paginate" />
  </template>
  <OpeningDetailDrawer v-if="detail && readable" :company="company" :opening-id="detail" @revised="refresh" @close="detail = undefined" @denied="emit('denied')" />
  <OpeningDialog v-if="dialog && canSubmit()" :company="company" :target="dialog.target" :command="dialog.command" :departments="createDepartments"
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
