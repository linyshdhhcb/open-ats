<!--
  * 心跳记录
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-card size="small" :bordered="false" :hoverable="true">
    <a-alert :message="$ui('服务心跳')" :description="$ui('查看各服务实例的 IP、进程号和最近一次心跳时间。')" />

    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item :label="$ui('关键字')" class="ats-query-form-item">
          <a-input style="width: 300px" v-model:value="queryForm.keywords" :placeholder="$ui('关键字')" />
        </a-form-item>

        <a-form-item :label="$ui('心跳时间')" class="ats-query-form-item">
          <a-range-picker @change="changeCreateDate" v-model:value="createDateRange" :presets="defaultChooseTimeRange" style="width: 240px" />
        </a-form-item>

        <a-form-item class="ats-query-form-item ats-margin-left10">
          <a-button-group>
            <a-button type="primary" @click="onSearch">
              <template #icon>
                <SearchOutlined />
              </template>
              {{ $ui('查询') }}
            </a-button>
            <a-button @click="resetQuery">
              <template #icon>
                <ReloadOutlined />
              </template>
              {{ $ui('重置') }}
            </a-button>
          </a-button-group>
        </a-form-item>
      </a-row>
    </a-form>
    <a-row justify="end">
      <TableOperator class="ats-margin-bottom5" v-model="columns" :tableId="TABLE_ID_CONST.SUPPORT.HEART_BEAT" :refresh="ajaxQuery" />
    </a-row>
    <a-table
      size="small"
      bordered
      :loading="tableLoading"
      class="ats-margin-top10"
      :dataSource="tableData"
      :columns="columns"
      rowKey="heartBeatRecordId"
      :pagination="false"
    />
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
        @change="ajaxQuery"
        :show-total="(total: number) => $t('list.total', { count: total })"
      />
    </div>
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Heartbeat } from '/@/types/system/health-types';
  import { onMounted, reactive, ref } from 'vue';
  import { healthApi } from '/@/api/system/health-api';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useTimeRanges } from '/@/composables/use-time-ranges';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';

  const defaultTimeRanges = useTimeRanges();

  //------------------------ 时间选择 ---------------------
  const defaultChooseTimeRange = defaultTimeRanges;
  const createDateRange = ref([]);
  // 时间变动
  function changeCreateDate(_dates: unknown, dateStrings: [string, string]) {
    queryForm.startDate = dateStrings[0];
    queryForm.endDate = dateStrings[1];
  }

  //------------------------ 表格渲染 ---------------------

  const columns = ref([
    {
      get title() { return ui('项目路径'); },
      dataIndex: 'projectPath',
      ellipsis: true,
    },
    {
      get title() { return ui('服务器ip'); },
      dataIndex: 'serverIp',
      ellipsis: true,
    },
    {
      get title() { return ui('进程号'); },
      dataIndex: 'processNo',
      width: 100,
    },
    {
      get title() { return ui('进程开启时间'); },
      dataIndex: 'processStartTime',
      width: 150,
    },
    {
      get title() { return ui('心跳当前时间'); },
      dataIndex: 'heartBeatTime',
      width: 150,
    },
  ]);

  const queryFormState = {
    pageNum: 1,
    pageSize: 10,
    keywords: '',
    startDate: undefined,
    endDate: undefined,
  };
  const queryForm = reactive<Parameters<typeof healthApi.getPage>[0]>({ ...queryFormState });
  const tableLoading = ref(false);
  const tableData = ref<Heartbeat[]>([]);
  const total = ref(0);

  function resetQuery() {
    Object.assign(queryForm, queryFormState);
    createDateRange.value = [];
    ajaxQuery();
  }

  function onSearch() {
    queryForm.pageNum = 1;
    ajaxQuery();
  }

  async function ajaxQuery() {
    try {
      tableLoading.value = true;
      let responseModel = await healthApi.getPage(queryForm);
      const list = responseModel.data.list;
      total.value = responseModel.data.total;
      tableData.value = list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  onMounted(ajaxQuery);
</script>
