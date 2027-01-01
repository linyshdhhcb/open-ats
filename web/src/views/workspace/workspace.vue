<script setup lang="ts">
  import TeamHub from '/@/views/opening/components/team-hub.vue';
  import { computed, onActivated, onDeactivated, onMounted, onScopeDispose, shallowRef, watch } from 'vue';
  import { useRoute, useRouter } from 'vue-router';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import PrivacyDrawer from './components/privacy-drawer.vue';
  import { message } from 'ant-design-vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { workbenchApi } from '/@/api/workbench/workbench-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { useUserStore } from '/@/store/auth/user-store';
  import { ui } from '/@/i18n/ui';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { canManage, workLabels, workLocation, workRange } from '/@/utils/workspace-utils';
  import type { WorkAction, WorkItem, WorkQuery, WorkScope, WorkStatus } from '/@/types/workspace/workspace-types';
  import WorkManagementDialog from './components/work-management-dialog.vue';
  import WorkCalendar from './components/work-calendar.vue';

  const user = useUserStore();
  const router = useRouter();
  const active = shallowRef(true);
  const route = useRoute();
  const privacy = shallowRef<{ company?: number; work?: string }>();
  const { data: privacyContext } = useAuthorizedQuery(
    () => active.value && hasWebPermission('privacy:query') ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const privacyCompanies = computed(() => (privacyContext.value?.companies || []).filter(company =>
    company.assignments.some(grant => grant.employeeId === user.employeeId && grant.status === 'ACTIVE' &&
      grant.actions.some(code => code.startsWith('PRIVACY_')))));
  watch([() => route.query.work, privacyCompanies], ([work, companies]) => {
    const company = Number(route.query.company);
    if (typeof work === 'string' && /^(?:PRIVACY|RETENTION)-[0-9]+-[0-9]+$/.test(work) && companies.some(c => c.companyId === company))
      privacy.value = { company, work };
  }, { immediate: true });
  function closePrivacy() {
    privacy.value = undefined;
    if (/^(PRIVACY|RETENTION)-/.test(String(route.query.work))) router.replace({ path: '/home' });
  }
  const operation = shallowRef<{ item: WorkItem; action: WorkAction }>();
  const search = shallowRef('');
  const range = shallowRef<[string, string]>();
  const defaults = (scope: WorkScope): WorkQuery => ({ scope, pageNum: 1, pageSize: 10 });
  const filters = shallowRef(defaults('MINE'));
  const labels = { PENDING: '待办', OVERDUE: '已逾期', DONE: '已办' };
  const colors = { PENDING: 'processing', OVERDUE: 'error', DONE: 'success' };
  const kinds = computed(() => Object.entries(workLabels).map(([value, name]) => ({ value, label: ui(name) })));
  const { data, loading, refresh } = useAuthorizedQuery(() => active.value ? filters.value : null,
    async body => (await workbenchApi.queryPage(body)).data,
    () => { if (filters.value.scope === 'TEAM') reset('MINE'); });
  const statuses = computed<{ label: string; count?: number; value?: WorkStatus }[]>(() => {
    const counts = data.value?.counts;
    return [
      { label: '全部事项', count: counts && counts.pending + counts.done },
      { label: labels.PENDING, value: 'PENDING', count: counts?.pending },
      { label: labels.OVERDUE, value: 'OVERDUE', count: counts?.overdue },
      { label: labels.DONE, value: 'DONE', count: counts?.done },
    ];
  });
  const owners = computed(() => data.value?.owners.map(owner => ({ value: owner.id, label: owner.name })));
  function permitted(item: WorkItem, action: WorkAction) {
    return canManage(item, action, filters.value.scope, user.employeeId, hasWebPermission('workbench:remind'));
  }
  function finish(saved: boolean) {
    if (saved) message.success(ui(operation.value?.action === 'remind' ? '催办已发送' : '期限已更新'));
    else message.warning(ui('事项已更新或已无权查看'));
    operation.value = undefined;
    refresh();
  }
  function reset(scope: WorkScope) {
    operation.value = undefined;
    search.value = '';
    range.value = undefined;
    filters.value = defaults(scope);
  }
  function filter(change: Partial<WorkQuery>) {
    filters.value = { ...filters.value, ...change, pageNum: 1 };
  }
  function chooseDates(value?: [string, string]) {
    range.value = value?.length ? value : undefined;
    filters.value = { ...filters.value, from: undefined, to: undefined, ...workRange(range.value), pageNum: 1 };
  }
  function open(item: WorkItem) {
    if (item.kind === 'PRIVACY') {
      privacy.value = { company: item.companyId, work: item.itemKey };
      return;
    }
    const location = workLocation(item);
    if (location && user.isCurrentSession()) router.push(location);
  }
  function onFocus() {
    if (active.value && !loading.value && !operation.value) refresh();
  }
  watch(() => user.token, () => { privacy.value = undefined; reset('MINE'); }, { flush: 'sync' });
  onMounted(() => window.addEventListener('focus', onFocus));
  onScopeDispose(() => window.removeEventListener('focus', onFocus));
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; privacy.value = undefined; operation.value = undefined; });
</script>

<template>
  <main v-if="active">
    <header>
      <h2>{{ $ui('招聘工作台') }}</h2>
      <a-space wrap>
        <TeamHub />
        <a-button v-if="privacyCompanies.length" @click="privacy = {}">{{ $ui('隐私请求') }}</a-button>
        <a-radio-group v-if="data?.canViewTeam || filters.scope === 'TEAM'" :value="filters.scope" button-style="solid"
          :aria-label="$ui('查看范围')" @change="reset($event.target.value)">
          <a-radio-button value="MINE">{{ $ui('我的事项') }}</a-radio-button>
          <a-radio-button value="TEAM">{{ $ui('团队事项') }}</a-radio-button>
        </a-radio-group>
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <div class="board">
      <a-card class="tasks">
        <div class="ats-list-toolbar">
          <a-input-search v-model:value="search" class="keyword" allow-clear :maxlength="80" :placeholder="$ui('职位、候选人、负责人或应聘编号')"
            :aria-label="$ui('搜索事项')" @search="filter({ keyword: search.trim() || undefined })" />
          <a-select :value="filters.kind" class="select" :options="kinds" allow-clear :placeholder="$ui('全部类型')"
            :aria-label="$ui('事项类型')" @change="(value: WorkQuery['kind']) => filter({ kind: value })" />
          <a-select v-if="filters.scope === 'TEAM'" :value="filters.ownerId" class="select" :options="owners" allow-clear show-search
            option-filter-prop="label" :placeholder="$ui('全部负责人')" :aria-label="$ui('负责人')" @change="(value?: number) => filter({ ownerId: value })" />
          <a-range-picker class="dates" :value="range" value-format="YYYY-MM-DD" :aria-label="$ui('安排或截止日期')" @change="chooseDates" />
          <a-button type="link" @click="reset(filters.scope)">{{ $ui('重置') }}</a-button>
        </div>
        <a-radio-group class="states" :value="filters.status || 'ALL'" :aria-label="$ui('办理状态')"
          @change="filter({ status: $event.target.value === 'ALL' ? undefined : $event.target.value })">
          <a-radio-button v-for="tab in statuses" :key="tab.label" :value="tab.value || 'ALL'">
            {{ $ui(tab.label) }} <strong>{{ tab.count ?? '—' }}</strong>
          </a-radio-button>
        </a-radio-group>
        <a-result v-if="!loading && !data" status="warning" :title="$ui('工作台加载失败')">
          <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
        </a-result>
        <a-list v-else :loading="loading" :data-source="data?.list ?? []" row-key="itemKey"
          :locale="{ emptyText: $ui('当前范围内暂无事项') }">
          <template #renderItem="{ item }: { item: WorkItem }">
            <a-list-item :data-work-kind="item.kind">
              <div class="task-row">
                <div class="identity">
                  <strong>{{ item.openingTitle || $ui('匿名筛选') }}</strong>
                  <span v-if="item.candidateName"> · {{ item.candidateName }}</span>
                  <div class="meta">
                    {{ $ui(workLabels[item.kind]) }}
                    <span v-if="item.roundNo"> · {{ $ui('轮次') }} {{ item.roundNo }}</span>
                    <span v-if="item.taskId"> · {{ $ui('任务 #') }}{{ item.taskId }}</span>
                    <span v-else-if="item.applicationId"> · {{ $ui('应聘 #') }}{{ item.applicationId }}</span>
                    <span v-if="item.ownerName"> · {{ item.ownerName }}</span>
                  </div>
                </div>
                <div class="timing">
                  <a-tag :color="colors[item.status]">{{ $ui(labels[item.status]) }}</a-tag>
                  <time v-if="item.scheduledAt || item.dueAt" :datetime="item.scheduledAt || item.dueAt">
                    {{ item.scheduledAt ? $ui('安排时间') : $ui('截止时间') }} · {{ displayTime(item.scheduledAt || item.dueAt || '') }}
                  </time>
                  <time v-if="item.scheduledAt && item.dueAt" :datetime="item.dueAt">{{ $ui('截止时间') }} · {{ displayTime(item.dueAt) }}</time>
                  <span v-if="item.status === 'PENDING' && item.remainingMinutes != null" class="remaining">
                    {{ $ui('剩余工作分钟') }} · {{ item.remainingMinutes }}
                  </span>
                </div>
                <div class="action">
                  <a-button v-if="workLocation(item)" type="link" @click="open(item)">
                    {{ item.canAct ? $ui('办理') : $ui('查看') }}
                  </a-button>
                  <a-button v-if="permitted(item, 'remind')" type="link" size="small" @click="operation = { item, action: 'remind' }">
                    {{ $ui('催办') }}
                  </a-button>
                  <a-button v-if="permitted(item, 'deadline')" type="link" size="small" @click="operation = { item, action: 'deadline' }">
                    {{ $ui('设置期限') }}
                  </a-button>
                </div>
              </div>
            </a-list-item>
          </template>
        </a-list>
        <a-pagination v-if="data?.total" :current="filters.pageNum" :page-size="filters.pageSize" :total="data.total" :show-size-changer="false"
          :show-total="(n: number) => $t('list.total', { count: n })" @change="(pageNum: number) => filters = { ...filters, pageNum }" />
      </a-card>
      <WorkCalendar :items="data?.calendar ?? []" :range="range" @filter="chooseDates" />
    </div>
    <PrivacyDrawer v-if="privacy && privacyCompanies.length" :companies="privacyCompanies" :initial-company="privacy.company"
      :work="privacy.work" @close="closePrivacy" @saved="refresh" />
    <WorkManagementDialog v-if="operation" v-bind="operation" :scope="filters.scope" @close="operation = undefined"
      @saved="finish(true)" @conflict="finish(false)" @denied="finish(false)" />
  </main>
</template>

<style scoped lang="less">
  main { container-type: inline-size; }
  header { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
  h2 { margin: 0; color: inherit; font-size: 22px; font-weight: 600; }
  .board { display: grid; gap: 16px; grid-template-columns: minmax(0, 1fr) 315px; align-items: start; }
  .keyword { flex: 1 1 260px; }
  .select { flex: 1 0 130px; }
  .dates { width: 255px; }
  .states { margin-bottom: 12px; display: flex; flex-wrap: wrap; row-gap: 4px; }
  .states strong { font-variant-numeric: tabular-nums; margin-inline-start: 4px; }
  .task-row { display: grid; grid-template-columns: minmax(0, 1fr) auto minmax(70px, max-content); width: 100%; align-items: center; gap: 12px; }
  .identity { overflow-wrap: anywhere; }
  .identity strong { font-size: 15px; }
  .meta, time, .remaining { display: block; margin-top: 4px; opacity: .72; font-size: 13px; }
  .timing { text-align: right; }
  .timing :deep(.ant-tag) { margin-inline-end: 0; }
  .action { display: flex; flex-direction: column; align-items: flex-end; gap: 2px; }
  .action :deep(.ant-btn) { padding-inline: 0; }
  .ant-pagination { text-align: right; margin-block-start: 16px; }
  @container (max-width: 935px) {
    .board { grid-template-columns: minmax(0, 1fr); }
  }
  @container (max-width: 620px) {
    .task-row { grid-template-columns: minmax(0, 1fr) auto; gap: 8px; }
    .timing { grid-row: 2; text-align: left; grid-column: 1 / -1; }
    .timing time { display: inline; margin-left: 8px; }
    .states :deep(.ant-radio-button-wrapper) { padding-inline: 8px; }
    .tasks :deep(.ant-card-body) { padding: 14px; }
    .tasks :deep(.ant-list-item) { padding-inline: 0; }
    .states { display: grid; grid-template-columns: repeat(2, 1fr); text-align: center; gap: 4px; }
    .states :deep(.ant-radio-button-wrapper) { border: 1px solid; border-radius: 6px; }
    .states :deep(.ant-radio-button-wrapper::before) { display: none; }
  }
</style>
