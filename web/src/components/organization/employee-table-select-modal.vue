<!--
  * 员工 表格 弹窗 选择框
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal v-model:open="visible" :width="900" title="选择在用员工" :ok-button-props="{ disabled: !ready || !newEmployeeIds.length }" @cancel="closeModal" @ok="onSelectEmployee">
    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item label="关键字" class="ats-query-form-item">
          <a-input style="width: 150px" v-model:value="params.keyword" placeholder="关键字" />
        </a-form-item>
        <a-form-item label="部门" class="ats-query-form-item">
          <DepartmentTreeSelect style="width: 200px" v-model:value="params.departmentId" />
        </a-form-item>
        <a-form-item class="ats-query-form-item ats-margin-left10">
          <a-button type="primary" @click="onSearch">
            <template #icon>
              <SearchOutlined />
            </template>
            查询
          </a-button>
          <a-button @click="reset" class="ats-margin-left10">
            <template #icon>
              <ReloadOutlined />
            </template>
            重置
          </a-button>
        </a-form-item>
      </a-row>
    </a-form>
    <a-table
      :row-selection="{ selectedRowKeys: selectedRowKeyList, onChange: onSelectChange, getCheckboxProps, preserveSelectedRowKeys: true }"
      :loading="tableLoading"
      size="small"
      :columns="columns"
      :data-source="page?.list ?? []"
      :pagination="false"
      bordered
      rowKey="employeeId"
      :scroll="{ y: 300 }"
    >
      <template #bodyCell="{ text, column }">
        <template v-if="column.dataIndex === 'disabledFlag'">
          <a-tag :color="text ? 'error' : 'processing'">{{ text ? '禁用' : '启用' }}</a-tag>
        </template>

        <template v-if="column.dataIndex === 'gender'">
          <span>{{ $enumPlugin.getDescByValue('GENDER_ENUM', text) }}</span>
        </template>
      </template>
    </a-table>
    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="params.pageSize"
        v-model:current="params.pageNum"
        v-model:pageSize="params.pageSize"
        :total="page?.total ?? 0"
        @change="queryEmployee"
        :show-total="(total: number) => `共${total}条`"
      />
    </div>
  </a-modal>
</template>
<script setup lang="ts">
  import type { Employee } from '/@/types/organization/employee-types';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { computed, reactive, ref } from 'vue';
  import { employeeApi } from '/@/api/organization/employee-api';
  import { PAGE_SIZE, PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import DepartmentTreeSelect from './department-tree-select.vue';

  const emit = defineEmits<{ selectData: [ids: number[]] }>();
  defineExpose({ showModal, closeModal });

  const visible = ref(false);
  const defaultParams = { departmentId: undefined, keyword: '', pageNum: 1, pageSize: PAGE_SIZE };
  const params = reactive({ ...defaultParams });
  const { data: page, loading: tableLoading, ready, refresh: queryEmployee } = useAuthorizedQuery(
    () => visible.value && hasWebPermission('system:role:employee:add') ? true : null,
    async () => (await employeeApi.getPage({ ...params, disabledFlag: false })).data
  );

  const originalIds = ref(new Set<string>());
  const selectedRowKeyList = ref<number[]>([]);
  const newEmployeeIds = computed(() => selectedRowKeyList.value.filter((id) => !originalIds.value.has(String(id))));

  function showModal(ids: number[]) {
    originalIds.value = new Set(ids.map(String));
    selectedRowKeyList.value = [...ids];
    visible.value = true;
  }

  function closeModal() {
    visible.value = false;
    Object.assign(params, defaultParams);
    selectedRowKeyList.value = [];
    originalIds.value.clear();
  }

  function reset() {
    Object.assign(params, defaultParams);
    queryEmployee();
  }

  function onSearch() {
    params.pageNum = 1;
    queryEmployee();
  }

  function onSelectChange(selectedRowKeys: number[]) {
    selectedRowKeyList.value = selectedRowKeys;
  }

  function onSelectEmployee() {
    if (!ready.value || !newEmployeeIds.value.length) return;
    emit('selectData', newEmployeeIds.value);
    closeModal();
  }

  function getCheckboxProps(record: Employee) {
    return { disabled: record.disabledFlag !== false || originalIds.value.has(String(record.employeeId)) };
  }

  const columns = [
    {
      title: '姓名',
      dataIndex: 'actualName',
    },
    {
      title: '手机号',
      dataIndex: 'phone',
    },
    {
      title: '性别',
      dataIndex: 'gender',
    },
    {
      title: '登录账号',
      dataIndex: 'loginName',
    },
    {
      title: '状态',
      dataIndex: 'disabledFlag',
    },
  ];
</script>
