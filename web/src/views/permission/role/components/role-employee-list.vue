<!--
  * 角色 员工 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, reactive, ref, shallowRef, useTemplateRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { useSelectedRoleId } from '../composables/use-selected-role-id';
  import { roleApi } from '/@/api/permission/role-api';
  import { PAGE_SIZE, showTableTotal, PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import EmployeeTableSelectModal from '/@/components/organization/employee-table-select-modal.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const selectRoleId = useSelectedRoleId();
  const canAdd = computed(() => hasWebPermission('system:role:employee:add'));
  const canRemove = computed(() => hasWebPermission('system:role:employee:delete'));
  const canBatchRemove = computed(() => hasWebPermission('system:role:employee:batch:delete'));
  const query = reactive({ pageNum: 1, pageSize: PAGE_SIZE, keywords: '', residual: false });
  const selected = ref<number[]>([]);
  const saving = shallowRef(false);
  const opening = shallowRef(false);
  const confirmation = shallowRef<{ ids: number[]; batch: boolean }>();
  const picker = useTemplateRef('picker');

  watch(selectRoleId, () => {
    query.pageNum = 1;
    query.keywords = '';
    query.residual = false;
  }, { flush: 'sync' });

  const { data: page, ready, loading, refresh, capture } = useAuthorizedQuery(
    () => hasWebPermission('system:role:employee:query') ? selectRoleId.value : null,
    async (roleId) => {
      const params = { ...query, roleId };
      const { data } = await roleApi.getEmployeePage(params);
      // An ID is the only field needed to review or remove a residual association.
      return params.residual ? { ...data, list: data.list.map(({ employeeId }) => ({ employeeId })) } : data;
    }
  );

  watch([page, canAdd, canRemove, canBatchRemove], () => {
    selected.value = [];
    confirmation.value = undefined;
    picker.value?.closeModal();
  }, { flush: 'sync' });

  function search(reset = false) {
    if (reset) query.keywords = '';
    query.pageNum = 1;
    refresh();
  }

  function switchView() {
    query.residual = !query.residual;
    search(true);
  }

  const columns = computed(() => [
    ...(query.residual ? [{ get title() { return ui('员工 ID'); }, dataIndex: 'employeeId' }] : [
      { get title() { return ui('姓名'); }, dataIndex: 'actualName' },
      { get title() { return ui('手机号'); }, dataIndex: 'phone' },
      { get title() { return ui('登录账号'); }, dataIndex: 'loginName' },
      { get title() { return ui('部门'); }, dataIndex: 'departmentName' },
      { get title() { return ui('状态'); }, dataIndex: 'disabledFlag' },
    ]),
    ...(canRemove.value ? [{ get title() { return ui('操作'); }, dataIndex: 'operate', width: 100 }] : []),
  ]);
  const selection = computed(() => canBatchRemove.value ? {
    selectedRowKeys: selected.value,
    onChange: (keys: number[]) => { selected.value = keys; },
  } : undefined);

  async function openPicker() {
    const roleId = selectRoleId.value;
    if (!roleId || !ready.value || !canAdd.value || query.residual || opening.value || saving.value) return;
    const current = capture();
    opening.value = true;
    try {
      const { data } = await roleApi.getSelectedIds(roleId);
      if (current() && canAdd.value) picker.value?.showModal(data);
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      opening.value = false;
    }
  }

  function confirmRemoval(employeeId?: number) {
    const batch = employeeId === undefined;
    const ids = batch ? [...selected.value] : [employeeId];
    if (!ready.value || !ids.length || !(batch ? canBatchRemove.value : canRemove.value)) return;
    confirmation.value = { ids, batch };
  }

  function removeMembers() {
    const request = confirmation.value;
    if (!request) return;
    confirmation.value = undefined;
    changeMembers(request.batch ? 'batch' : 'remove', request.ids);
  }

  async function changeMembers(action: 'add' | 'remove' | 'batch', employeeIdList: number[]) {
    const roleId = selectRoleId.value;
    if (!roleId || !ready.value || !employeeIdList.length || saving.value) return;
    const current = capture();
    saving.value = true;
    try {
      if (action === 'add') {
        if (!canAdd.value || query.residual) return;
        await roleApi.batchAddEmployees({ roleId, employeeIdList });
      } else if (action === 'batch') {
        if (!canBatchRemove.value) return;
        await roleApi.batchRemoveEmployees({ roleId, employeeIdList });
      } else {
        if (!canRemove.value) return;
        await roleApi.removeEmployee(employeeIdList[0], roleId);
      }
      if (!current()) return;
      message.success(action === 'add' ? '添加成功' : '移除成功');
      if (action !== 'add' && page.value?.list.length === employeeIdList.length && query.pageNum > 1) query.pageNum--;
      await refresh();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      saving.value = false;
    }
  }
</script>

<template>
  <div>
    <div class="header">
      <a-space v-if="!query.residual">
        <a-input style="width: 220px" v-model:value="query.keywords" :placeholder="$ui('姓名/手机号/登录账号')" @pressEnter="search()" />
        <a-button type="primary" @click="search()">{{ $ui('搜索') }}</a-button>
        <a-button @click="search(true)">{{ $ui('重置') }}</a-button>
      </a-space>
      <span v-else>{{ $ui('仅显示已删除或不存在的员工关联，解除后不影响正常成员。') }}</span>
      <a-space>
        <a-button @click="switchView" :disabled="saving">{{ query.residual ? $ui('返回成员列表') : $ui('查看残留关联') }}</a-button>
        <a-button v-if="!query.residual && canAdd" type="primary" :loading="opening" :disabled="!ready || saving" @click="openPicker">
          {{ $ui('添加员工') }}
        </a-button>
        <a-button v-if="canBatchRemove" type="primary" danger :disabled="!ready || saving || !selected.length" @click="confirmRemoval()">
          {{ query.residual ? $ui('批量解除') : $ui('批量移除') }}
        </a-button>
      </a-space>
    </div>
    <a-table
      :loading="loading || saving"
      :dataSource="page?.list ?? []"
      :columns="columns"
      :pagination="false"
      :scroll="{ y: 400 }"
      rowKey="employeeId"
      :row-selection="selection"
      size="small"
      bordered
    >
      <template #bodyCell="{ text, record, column }">
        <a-tag v-if="column.dataIndex === 'disabledFlag'" :color="text ? 'error' : 'processing'">{{ text ? $ui('禁用') : $ui('启用') }}</a-tag>
        <a v-else-if="column.dataIndex === 'operate' && canRemove" @click="confirmRemoval(record.employeeId)">
          {{ query.residual ? $ui('解除关联') : $ui('移除') }}
        </a>
      </template>
    </a-table>
    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger showQuickJumper show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        v-model:current="query.pageNum"
        v-model:pageSize="query.pageSize"
        :disabled="loading || saving"
        :total="page?.total ?? 0"
        @change="refresh"
        :show-total="showTableTotal"
      />
    </div>
    <EmployeeTableSelectModal v-if="canAdd && ready && !query.residual" ref="picker" @selectData="changeMembers('add', $event)" />
    <a-modal
      :open="!!confirmation" :title="query.residual ? $ui('解除残留关联') : $ui('移除角色成员')"
      ok-type="danger" :ok-text="$ui('确定')" @ok="removeMembers" @cancel="confirmation = undefined"
    >
      {{ $ui('确定移除所选的') }} {{ confirmation?.ids.length }} {{ $ui('个角色关联吗？') }}
    </a-modal>
  </div>
</template>
<style scoped lang="less">
  .header {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin: 20px 0;
  }
</style>
