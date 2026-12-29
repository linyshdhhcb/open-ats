<!--
  * 登录失败锁定
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <!---------- 查询表单form begin ----------->
  <a-form class="ats-query-form">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('登录名')" class="ats-query-form-item">
        <a-input style="width: 300px" v-model:value="queryForm.loginName" :placeholder="$ui('登录名')" />
      </a-form-item>
      <a-form-item :label="$ui('快速筛选')" class="ats-query-form-item">
        <a-radio-group v-model:value="queryForm.lockFlag" @change="onSearch" button-style="solid">
          <a-radio-button :value="undefined">{{ $ui('全部') }}</a-radio-button>
          <a-radio-button :value="true">{{ $ui('已锁定') }}</a-radio-button>
          <a-radio-button :value="false">{{ $ui('未锁定') }}</a-radio-button>
        </a-radio-group>
      </a-form-item>
      <a-form-item :label="$ui('锁定时间')" class="ats-query-form-item">
        <a-range-picker
          v-model:value="dateRange"
          :presets="defaultTimeRanges"
          style="width: 220px"
          @change="onChangeLoginLockBeginTime"
        />
      </a-form-item>
      <a-form-item class="ats-query-form-item">
        <a-button-group>
          <a-button type="primary" @click="onSearch">
            <template #icon>
              <SearchOutlined />
            </template>
            {{ $ui('查询') }}
          </a-button>
          <a-button @click="resetQuery" class="ats-margin-left10">
            <template #icon>
              <ReloadOutlined />
            </template>
            {{ $ui('重置') }}
          </a-button>
        </a-button-group>
      </a-form-item>
    </a-row>
  </a-form>
  <!---------- 查询表单form end ----------->

  <a-card size="small" :bordered="false" :hoverable="true">
    <!---------- 表格操作行 begin ----------->
    <a-row class="ats-table-btn-block">
      <div class="ats-table-operate-block">
        <a-button @click="confirmBatchDelete" danger :disabled="selectedRowKeyList.length === 0">
          <template #icon>
            <DeleteOutlined />
          </template>
          {{ $ui('解除锁定') }}
        </a-button>
      </div>
      <div class="ats-table-setting-block">
        <TableOperator v-model="columns"  :refresh="queryData" />
      </div>
    </a-row>
    <!---------- 表格操作行 end ----------->

    <!---------- 表格 begin ----------->
    <a-table
      size="small"
      :dataSource="tableData"
      :columns="columns"
      rowKey="loginFailId"
      bordered
      :loading="tableLoading"
      :pagination="false"
      :row-selection="{ selectedRowKeys: selectedRowKeyList, onChange: onSelectChange }"
    >
      <template #bodyCell="{ text, column }">
        <template v-if="column.dataIndex === 'userType'">
          <span>{{ $enumPlugin.getDescByValue('USER_TYPE_ENUM', text) }}</span>
        </template>
        <template v-if="column.dataIndex === 'lockFlag'">
          <template v-if="text">
            <a-tag color="error">{{ $ui('已锁定') }}</a-tag>
          </template>
          <template v-if="!text">
            <a-tag color="success">{{ $ui('未锁定') }}</a-tag>
          </template>
        </template>
      </template>
    </a-table>
    <!---------- 表格 end ----------->

    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="queryForm.pageSize"
        v-model:current="queryForm.pageNum"
        v-model:pageSize="queryForm.pageSize"
        :total="total"
        @change="onSearch"
        :show-total="(total: number) => $t('list.total', { count: total })"
      />
    </div>
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Dayjs } from 'dayjs';
  import type { LoginFail } from '/@/types/auth/login-fail-types';
  import { reactive, ref, onMounted } from 'vue';
  import { message, Modal } from 'ant-design-vue';
  import { useLoading } from '/@/composables/use-loading';
  import { loginFailApi } from '/@/api/auth/login-fail-api';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { useTimeRanges } from '/@/composables/use-time-ranges';

  const pageLoading = useLoading();
  const defaultTimeRanges = useTimeRanges();

  // ---------------------------- 表格列 ----------------------------

  const columns = ref([
    {
      get title() { return ui('登录名'); },
      dataIndex: 'loginName',
    },
    {
      get title() { return ui('用户类型'); },
      dataIndex: 'userType',
    },
    {
      get title() { return ui('登录失败次数'); },
      dataIndex: 'loginFailCount',
    },
    {
      get title() { return ui('锁定状态'); },
      dataIndex: 'lockFlag',
    },
    {
      get title() { return ui('锁定开始时间'); },
      dataIndex: 'loginLockBeginTime',
    },
    {
      get title() { return ui('创建时间'); },
      dataIndex: 'createTime',
    },
    {
      get title() { return ui('更新时间'); },
      dataIndex: 'updateTime',
    },
  ]);

  // ---------------------------- 查询数据表单和方法 ----------------------------

  const queryFormState = {
    loginName: undefined, //登录名
    lockFlag: true, // 锁定状态
    loginLockBeginTimeBegin: undefined, //登录失败锁定时间 开始
    loginLockBeginTimeEnd: undefined, //登录失败锁定时间 结束
    pageNum: 1,
    pageSize: 10,
  };
  // 查询表单form
  const dateRange = ref<[Dayjs, Dayjs] | null>(null);
  const queryForm = reactive<Parameters<typeof loginFailApi.getPage>[0]>({ ...queryFormState });
  // 表格加载loading
  const tableLoading = ref(false);
  // 表格数据
  const tableData = ref<LoginFail[]>([]);
  // 总数
  const total = ref(0);

  // 重置查询条件
  function resetQuery() {
    let pageSize = queryForm.pageSize;
    dateRange.value = null;
    Object.assign(queryForm, queryFormState);
    queryForm.pageSize = pageSize;
    queryForm.lockFlag = undefined;
    queryData();
  }

  // 查询数据

  function onSearch() {
    queryForm.pageNum = 1;
    queryData();
  }

  async function queryData() {
    tableLoading.value = true;
    try {
      let queryResult = await loginFailApi.getPage(queryForm);
      tableData.value = queryResult.data.list;
      total.value = queryResult.data.total;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  function onChangeLoginLockBeginTime(_dates: unknown, dateStrings: [string, string]) {
    queryForm.loginLockBeginTimeBegin = dateStrings[0];
    queryForm.loginLockBeginTimeEnd = dateStrings[1];
  }

  onMounted(queryData);

  // ---------------------------- 批量解除锁定 ----------------------------

  // 选择表格行
  const selectedRowKeyList = ref<number[]>([]);

  function onSelectChange(selectedRowKeys: number[]) {
    selectedRowKeyList.value = selectedRowKeys;
  }

  // 批量解除锁定
  function confirmBatchDelete() {
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要批量解除锁定这些数据吗?',
      okText: '解锁',
      okType: 'danger',
      onOk() {
        requestBatchDelete();
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  //请求批量删除
  async function requestBatchDelete() {
    try {
      pageLoading.show();
      await loginFailApi.batchRemove(selectedRowKeyList.value);
      message.success(ui('解锁成功'));
      queryData();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }
</script>
