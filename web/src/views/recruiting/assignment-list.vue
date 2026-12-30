<template>
  <a-card v-if="active" class="assignment-page">
    <header class="topbar">
      <div>
        <h2>{{ $ui('招聘分工') }}</h2>
        <div class="muted">{{ $ui('按公司和部门分配招聘职责，单独授权联系方式与薪资。') }}</div>
      </div>
      <a-space wrap>
        <a-select v-if="company" v-model:value="companyId" :aria-label="$ui('选择公司')" class="company"
          :options="companies.map(c => ({ value: c.companyId, label: c.companyName }))" />
        <TransferPanel v-if="transfer && hasWebPermission('recruiting:transfer')" :key="transfer.assignmentId" :grant="transfer" />
        <a-button :loading="context.loading.value" @click="context.refresh">
          <template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}
        </a-button>
        <a-button v-if="allowGrant" type="primary" @click="openDialog('grant')">
          <template #icon><PlusOutlined /></template>{{ $ui('新增分工') }}
        </a-button>
      </a-space>
    </header>

    <a-result v-if="context.loading.value" :title="$ui('正在读取招聘范围')"><template #icon><a-spin /></template></a-result>
    <a-result v-else-if="!context.ready.value" status="warning" :title="$ui('未能读取招聘范围')">
      <template #extra><a-button @click="context.refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <template v-else>
      <div v-if="user.administratorFlag" class="admin-strip">
        <div>
          <strong><SafetyCertificateOutlined /> {{ $ui('招聘管理员任命') }}</strong>
          <div class="muted">{{ $ui('按企业核准名单设置公司与首位招聘管理员。系统管理权限不包含招聘数据。') }}</div>
        </div>
        <a-space wrap>
          <a-button @click="openDialog('receipt')">{{ $ui('凭回执撤销任命') }}</a-button>
          <a-button :type="company ? 'default' : 'primary'" @click="openDialog('initialize')">{{ $ui('初始化公司') }}</a-button>
        </a-space>
      </div>

      <a-alert v-if="receipt && user.administratorFlag" type="success" show-icon closable @close="receipt = null">
        <template #message>{{ $ui('任命已完成，请保留回执以便后续撤销') }}</template>
        <template #description>
          {{ $ui('公司编号') }} {{ receipt.companyId }}　{{ $ui('分工编号') }} {{ receipt.assignmentId }}　{{ $ui('版本') }} {{ receipt.version }}
        </template>
      </a-alert>

      <a-empty v-if="!company" class="empty" :description="user.administratorFlag ? $ui('您尚无个人招聘分工') : $ui('暂无有效招聘分工，请联系招聘管理员')" />
      <section v-else>
        <div class="section-title">
          <strong>{{ allowRead ? $ui('公司分工') : $ui('我的分工') }}</strong>
          <a-select v-if="allowRead" :aria-label="$ui('筛选部门')" :placeholder="$ui('全部部门')" allow-clear class="department"
            :value="filter.departmentId" :options="departmentOptions" @change="changeDepartment" />
        </div>
        <div v-if="configuration.length" class="configuration">
          <BrandDialog v-if="active && company?.configActions?.includes('BRAND_CONFIG') && hasWebPermission('application:brand')"
            :key="company.companyId + '-' + user.employeeId" :company-id="company.companyId" />
          <span class="muted">{{ $ui('我的配置权限') }}</span>
          <a-tag v-for="label in configuration" :key="label">{{ $ui(label) }}</a-tag>
        </div>
        <a-result v-if="allowRead && !listing.ready.value && !listing.loading.value" status="warning" :title="$ui('分工列表加载失败')">
          <template #extra><a-button @click="context.refresh">{{ $ui('重新加载') }}</a-button></template>
        </a-result>
        <template v-else>
          <a-table row-key="assignmentId" :data-source="rows" :loading="allowRead && listing.loading.value"
            :pagination="false" :scroll="{ x: 840 }" :locale="{ emptyText: '当前范围内没有分工记录' }">
            <a-table-column :title="$ui('员工')" key="employee" :width="150">
              <template #default="{ record }">
                <strong>{{ record.employeeName }}</strong>
                <div class="muted detail">{{ $ui('员工编号') }} {{ record.employeeId }}</div>
              </template>
            </a-table-column>
            <a-table-column :title="$ui('职责与范围')" key="role" :width="155">
              <template #default="{ record }">
                {{ $ui(roleNames[record.roleCode] ?? '未知角色') }}
                <div class="muted detail">{{ record.departmentId == null ? $ui('全公司') : company?.departmentNames?.[record.departmentId] || $ui('部门 ') + record.departmentId }}</div>
              </template>
            </a-table-column>
            <a-table-column :title="$ui('操作与敏感字段')" key="permissions">
              <template #default="{ record }">
                <a-space v-if="record.fields.length" wrap :size="4">
                  <a-tag v-for="field in record.fields" :key="field" color="gold"><LockOutlined /> {{ $ui(fieldLabels[field]) ?? field }}</a-tag>
                </a-space>
                <details v-if="record.actions.length > 5" :key="record.assignmentId + '-' + record.version">
                  <summary>{{ $ui('查看') }} {{ record.actions.length }} {{ $ui('项操作权限') }}</summary>
                  <a-space wrap :size="4">
                    <a-tag v-for="action in record.actions" :key="action">{{ $ui(actionLabels[action]) ?? action }}</a-tag>
                  </a-space>
                </details>
                <a-space v-else wrap :size="4">
                  <a-tag v-for="action in record.actions" :key="action">{{ $ui(actionLabels[action]) ?? action }}</a-tag>
                </a-space>
              </template>
            </a-table-column>
            <a-table-column :title="$ui('状态 / 有效期')" key="status" :width="178">
              <template #default="{ record }">
                <a-badge :status="effectiveStatus(record, clock) === 'ACTIVE' ? 'success' : 'default'" :text="$ui(stateLabel(effectiveStatus(record, clock)))" />
                <div class="muted detail">{{ record.validUntil ? uiDateTime(record.validUntil) : $ui('未设截止时间') }}</div>
              </template>
            </a-table-column>
            <a-table-column v-if="allowRevoke" key="operate" :title="$ui('操作')" :width="80">
              <template #default="{ record }">
                <a-button v-if="canRevoke(record, company, user.employeeId)" type="link" danger size="small"
                  @click="openDialog('revoke', record)">{{ $ui('撤销') }}</a-button>
                <span v-else class="muted">—</span>
              </template>
            </a-table-column>
          </a-table>
          <a-pagination v-if="allowRead && listing.ready.value" class="pager" :current="filter.pageNum" :page-size="filter.pageSize"
            :total="listing.data.value?.total" :show-size-changer="true" :show-total="(n: number) => $t('list.total', { count: n })"
            @change="changePage" />
        </template>
      </section>
      <AssignmentDialog v-if="dialog && canSubmit()" :mode="dialog.mode" :company="company"
        :target="dialog.target" :receipt="receipt" :can-submit="canSubmit" @close="dialog = null" @saved="saved" @denied="reloadAccess" />
    </template>
  </a-card>
</template>

<script setup lang="ts">
  import { ui, uiDateTime } from '/@/i18n/ui';
  import { computed, onActivated, onDeactivated, ref, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import type { Assignment, AssignmentReceipt } from '/@/types/recruiting/assignment-types';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { actionLabels, canManage, canRevoke, configPermissions, effectiveStatus, fieldLabels } from './assignment-policy';
  import AssignmentDialog from './components/assignment-dialog.vue';
  import TransferPanel from './components/transfer-panel.vue';
  import BrandDialog from '../system/config/components/brand-dialog.vue';

  type Mode = 'initialize' | 'grant' | 'revoke' | 'receipt';
  const user = useUserStore();
  const active = ref(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const context = useAuthorizedQuery(
    () => active.value ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => context.data.value?.companies ?? []);
  const companyId = ref<number>();
  const company = computed(() => companies.value.find((item) => item.companyId === companyId.value));
  const departmentOptions = computed(() => company.value?.departmentIds.map(value => ({ value, label: company.value?.departmentNames?.[value] || ui('部门 ') + value })) ?? []);
  const clock = ref(Date.now());
  const transfer = computed(() => company.value?.assignments.find(row =>
    row.departmentId == null && row.employeeId === user.employeeId && row.validUntil &&
    row.actions.includes('TRANSFER_EXPORT') && effectiveStatus(row, clock.value) === 'ACTIVE'
  ));
  const manager = computed(() => canManage(company.value, user.employeeId, clock.value));
  const configuration = computed(() => manager.value ? configPermissions(company.value, user.employeeId) : []);
  const allowRead = computed(() => manager.value && hasWebPermission('recruiting:assignment:query'));
  const allowGrant = computed(() => manager.value && hasWebPermission('recruiting:assignment:grant'));
  const allowRevoke = computed(() => allowRead.value && hasWebPermission('recruiting:assignment:revoke'));
  const filter = shallowRef<{ pageNum: number; pageSize: number; departmentId?: number }>({ pageNum: 1, pageSize: 10 });
  const dialog = shallowRef<{ mode: Mode; target?: Assignment; current: () => boolean } | null>(null);
  const receipt = shallowRef<AssignmentReceipt | null>(null);

  watch(companies, (items) => {
    if (items.length && !items.some(item => item.companyId === companyId.value)) companyId.value = items[0].companyId;
  }, { immediate: true, flush: 'sync' });
  watch(() => user.token, () => {
    companyId.value = undefined;
    receipt.value = null;
  }, { flush: 'sync' });
  watch(company, () => {
    dialog.value = null;
    filter.value = { pageNum: 1, pageSize: 10 };
  }, { flush: 'sync' });

  const query = computed(() => allowRead.value && company.value ? { ...filter.value, companyId: company.value.companyId } : null);
  const listing = useAuthorizedQuery(() => query.value, async key => (await assignmentApi.assignments(key)).data);
  const rows = computed(() => allowRead.value ? listing.data.value?.list ?? [] : company.value?.assignments ?? []);
  const roleNames: Record<string, string> = { R02: '招聘管理员', R03: '招聘负责人', R04: '招聘 HR', R09: '面试官', R11: '录用审批人' };
  watch([company, rows, clock], (_, __, cleanup) => {
    // Expire local labels and action buttons at the next deadline, even on a page left open.
    let next = Infinity;
    for (const row of [...(company.value?.assignments ?? []), ...rows.value]) {
      if (row.status !== 'ACTIVE' || !row.validUntil) continue;
      const end = Date.parse(row.validUntil);
      if (end > clock.value) next = Math.min(next, end);
    }
    if (!Number.isFinite(next)) return;
    const wait = Math.min(2_147_483_647, Math.max(1, next - Date.now()));
    const timer = window.setTimeout(() => {
      clock.value = Date.now();
      if (!canSubmit()) dialog.value = null;
    }, wait);
    cleanup(() => window.clearTimeout(timer));
  });
  const statuses = { ACTIVE: '生效中', REVOKED: '已撤销', EXPIRED: '已过期', INACTIVE: '未生效' };
  function stateLabel(status: Assignment['status']) { return statuses[status] ?? '未知'; }

  function changeDepartment(departmentId?: number) {
    filter.value = { ...filter.value, departmentId, pageNum: 1 };
  }

  function changePage(pageNum: number, pageSize: number) {
    filter.value = { ...filter.value, pageSize, pageNum: filter.value.pageSize === pageSize ? pageNum : 1 };
  }

  function openDialog(mode: Mode, target?: Assignment) {
    dialog.value = { mode, target, current: mode === 'revoke' ? listing.capture() : context.capture() };
  }

  function canSubmit() {
    const state = dialog.value;
    if (!state?.current() || !active.value) return false;
    if (state.mode === 'initialize' || state.mode === 'receipt') return user.administratorFlag;
    if (!canManage(company.value, user.employeeId)) return false;
    if (state.mode === 'grant') return allowGrant.value;
    return allowRevoke.value && !!state.target && canRevoke(state.target, company.value, user.employeeId);
  }

  function reloadAccess() {
    dialog.value = null;
    context.refresh();
  }

  function saved(result: AssignmentReceipt) {
    if (!canSubmit()) return;
    const mode = dialog.value?.mode;
    if (mode === 'initialize') receipt.value = result;
    if (mode === 'receipt' && result.assignmentId === receipt.value?.assignmentId) receipt.value = null;
    message.success(mode === 'grant' ? '招聘分工已授权' : mode === 'initialize' ? '公司已初始化' : '分工已撤销');
    reloadAccess();
  }
</script>

<style scoped lang="less">
  .topbar, .admin-strip, .section-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 12px;
  }
  .topbar h2 { margin: 0 0 4px; color: inherit; font-size: 20px; font-weight: 600; }
  .muted { opacity: .68; }
  .detail { margin-top: 4px; font-size: 12px; }
  .admin-strip { margin: 20px 0; padding: 16px; border: 1px solid currentColor; border-color: color-mix(in srgb, currentColor 15%, transparent); border-radius: 8px; }
  .admin-strip strong { display: inline-block; margin-bottom: 6px; }
  .company { width: 210px; }
  .department { width: 165px; }
  .section-title { margin: 24px 0 12px; font-size: 16px; }
  .pager { margin-top: 16px; text-align: right; }
  .configuration { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; margin-bottom: 14px; }
  summary { cursor: pointer; margin: 4px 0; }
  .empty { padding: 48px 0; }
</style>
