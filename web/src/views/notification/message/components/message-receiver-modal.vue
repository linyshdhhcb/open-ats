<template>
  <a-modal v-model:open="visible" :title="$ui('推送人')" width="1100px" :ok-text="$ui('确定')" :cancel-text="$ui('取消')" @ok="onSubmit" @cancel="onClose" :zIndex="9999">
    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item :label="$ui('关键词搜索')" class="ats-query-form-item">
          <a-input v-model:value="queryParam.keyword" :style="{ width: '250px' }" :placeholder="$ui('请输入姓名')" />
        </a-form-item>
        <a-form-item class="ats-query-form-item">
          <a-button type="primary" @click="searchQuery">
            <template #icon>
              <SearchOutlined />
            </template>
            {{ $ui('查询') }}
          </a-button>
        </a-form-item>
        <a-form-item class="ats-query-form-item">
          <a-button @click="searchReset">
            <template #icon>
              <ReloadOutlined />
            </template>
            {{ $ui('重置') }}
          </a-button>
        </a-form-item>
      </a-row>
    </a-form>
    <a-table
      rowKey="employeeId"
      :loading="tableLoading"
      :columns="columns"
      :data-source="tableData"
      bordered
      :pagination="false"
      :row-selection="{
        selectedRowKeys: selectedRowKeyList,
        onChange: onSelectChange,
      }"
    >
    </a-table>
    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="queryParam.pageSize"
        v-model:current="queryParam.pageNum"
        v-model:pageSize="queryParam.pageSize"
        :total="total"
        @change="queryList"
        :show-total="(total: number) => $t('list.total', { count: total })"
      />
    </div>
  </a-modal>
</template>

<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Employee, EmployeeQuery } from '/@/types/organization/employee-types';
  import { reactive, ref } from 'vue';
  import { PAGE_SIZE, PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';
  import { employeeApi } from '/@/api/organization/employee-api';

  const pageLoading = useLoading();
  // ---------------查询条件----------------
  const queryParamState = {
    keyword: undefined,
    pageNum: 1,
    pageSize: PAGE_SIZE,
  };

  const queryParam = reactive<EmployeeQuery>({ ...queryParamState });
  const tableData = ref<Employee[]>([]);
  let tableLoading = ref(false);
  const total = ref(0);

  // 搜索
  function searchQuery() {
    queryList();
  }

  // 弹窗打开
  const visible = ref(false);
  // 重置
  function searchReset() {
    Object.assign(queryParam, queryParamState);
    queryList();
  }
  function showModal(receiverIdList: number[] = []) {
    selectedRowKeyList.value = receiverIdList;
    queryList();
    visible.value = true;
  }
  const columns = [
    {
      get title() { return ui('姓名'); },
      dataIndex: 'actualName',
      align: 'center',
    },
    {
      get title() { return ui('手机号'); },
      dataIndex: 'phone',
      align: 'center',
    },
  ];
  // ----------查询------------
  async function queryList() {
    try {
      tableLoading.value = true;
      let res = await employeeApi.getPage(queryParam);
      const list = res.data.list;
      total.value = res.data.total;
      tableData.value = list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  // 选择成绩表
  const selectedRowKeyList = ref<number[]>([]);
  const selectedRowsList = ref<Employee[]>([]);
  function onSelectChange(keyArray: number[], selectedRows: Employee[]) {
    selectedRowKeyList.value = keyArray;
    selectedRowsList.value = selectedRows;
  }

  // 弹窗管理
  function onClose() {
    visible.value = false;
    let nameList = selectedRowsList.value.map((item) => item.actualName);
    emit('reloadList', selectedRowKeyList.value, nameList);
  }
  const emit = defineEmits<{ reloadList: [ids: number[], names: string[]] }>();

  // 提交
  function onSubmit() {
    try {
      onClose();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }

  defineExpose({
    showModal,
  });
</script>

<style scoped lang="less"></style>
