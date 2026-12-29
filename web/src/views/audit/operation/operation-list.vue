<!--
  * 操作记录 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-form class="ats-query-form" v-privilege="'support:operateLog:query'">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('操作关键字')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.keywords" :placeholder="$ui('模块/操作内容')" />
      </a-form-item>
      <a-form-item :label="$ui('请求关键字')" class="ats-query-form-item">
        <a-input style="width: 270px" v-model:value="queryForm.requestKeywords" :placeholder="$ui('请求地址/请求方法/请求参数/返回结果')" />
      </a-form-item>
      <a-form-item :label="$ui('用户名称')" class="ats-query-form-item">
        <a-input style="width: 100px" v-model:value="queryForm.userName" :placeholder="$ui('用户名称')" />
      </a-form-item>

      <a-form-item :label="$ui('请求时间')" class="ats-query-form-item">
        <a-range-picker @change="changeCreateDate" v-model:value="createDateRange" :presets="defaultChooseTimeRange" style="width: 240px" />
      </a-form-item>

      <a-form-item :label="$ui('状态：')" class="ats-query-form-item">
        <a-radio-group v-model:value="queryForm.successFlag" @change="onSearch">
          <a-radio-button :value="undefined">{{ $ui('全部') }}</a-radio-button>
          <a-radio-button :value="true">{{ $ui('成功') }}</a-radio-button>
          <a-radio-button :value="false">{{ $ui('失败') }}</a-radio-button>
        </a-radio-group>
      </a-form-item>

      <a-form-item class="ats-query-form-item ats-margin-left10">
        <a-button-group>
          <a-button type="primary" @click="ajaxQuery">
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

  <a-card size="small" :bordered="false" :hoverable="true" >
    <a-row justify="end">
      <TableOperator class="ats-margin-bottom5" v-model="columns" :tableId="TABLE_ID_CONST.SUPPORT.CONFIG" :refresh="ajaxQuery" />
    </a-row>
    <a-table size="small" :loading="tableLoading" :dataSource="tableData" :columns="columns" bordered rowKey="operateLogId" :pagination="false">
      <template #bodyCell="{ text, record, column }">
        <template v-if="column.dataIndex === 'response'">
          <a-typography-text v-if="text && text.ok">{{ text ? text.msg : '-' }}</a-typography-text>
          <a-typography-text v-else type="warning">{{ text ? text.msg : '-' }}</a-typography-text>
        </template>

        <template v-if="column.dataIndex === 'successFlag'">
          <a-tag :color="text ? 'success' : 'error'">{{ text ? $ui('成功') : $ui('报错') }}</a-tag>
        </template>

        <template v-if="column.dataIndex === 'userAgent'">
          <div>{{ record.os }} / {{ record.browser }}  {{ record.device ? '/' + record.device : record.device }}</div>
        </template>

        <template v-if="column.dataIndex === 'operateUserType'">
          <div>{{ $enumPlugin.getDescByValue('USER_TYPE_ENUM', text) }}</div>
        </template>

        <template v-else-if="column.dataIndex === 'action'">
          <div class="ats-table-operate">
            <a-button @click="showDetail(record.operateLogId)" type="link" v-privilege="'support:operateLog:detail'">{{ $ui('详情') }}</a-button>
          </div>
        </template>
      </template>
    </a-table>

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

    <OperationDetailModal ref="detailModal" />
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { ClientInfo } from '/@/types/api-types';
  import type { AuditLog } from '/@/types/audit/operation-types';
  import { onMounted, reactive, ref } from 'vue';
  import OperationDetailModal from '/@/components/audit/operation-detail-modal.vue';
  import { operationApi } from '/@/api/audit/operation-api';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useTimeRanges } from '/@/composables/use-time-ranges';
  import uaparser from 'ua-parser-js';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';

  const defaultTimeRanges = useTimeRanges();

  const columns = ref([
    {
      get title() { return ui('用户'); },
      dataIndex: 'operateUserName',
      width: 70,
    },
    {
      get title() { return ui('类型'); },
      dataIndex: 'operateUserType',
      width: 50,
      ellipsis: true,
    },
    {
      get title() { return ui('操作模块'); },
      dataIndex: 'module',
      ellipsis: true,
    },
    {
      get title() { return ui('操作内容'); },
      dataIndex: 'content',
      ellipsis: true,
    },
    {
      get title() { return ui('请求路径'); },
      dataIndex: 'url',
      ellipsis: true,
    },
    {
      get title() { return ui('返回结果'); },
      dataIndex: 'response',
      ellipsis: true,
    },
    {
      get title() { return ui('IP地区'); },
      dataIndex: 'ipRegion',
      ellipsis: true,
      width: 150,
    },
    {
      get title() { return ui('客户端'); },
      dataIndex: 'userAgent',
      ellipsis: true,
    },
    {
      get title() { return ui('操作时间'); },
      dataIndex: 'createTime',
      width: 150,
    },
    {
      get title() { return ui('状态'); },
      dataIndex: 'successFlag',
      width: 60,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      fixed: 'right',
      width: 60,
    },
  ]);

  const queryFormState = {
    userName: '',
    requestKeywords: '',
    keywords: '',
    successFlag: undefined,
    startDate: undefined,
    endDate: undefined,
    pageNum: 1,
    pageSize: 10,
  };
  const queryForm = reactive<Parameters<typeof operationApi.getPage>[0]>({ ...queryFormState });
  const createDateRange = ref([]);
  const defaultChooseTimeRange = defaultTimeRanges;
  // 时间变动
  function changeCreateDate(_dates: unknown, dateStrings: [string, string]) {
    queryForm.startDate = dateStrings[0];
    queryForm.endDate = dateStrings[1];
  }

  const tableLoading = ref(false);
  const tableData = ref<(AuditLog & ClientInfo)[]>([]);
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
      let responseModel = await operationApi.getPage(queryForm);

      const list: (AuditLog & ClientInfo)[] = responseModel.data.list;
      for (const e of list) {
        if (e.response) {
          e.response = JSON.parse(e.response);
        }

        if (!e.userAgent) {
          continue;
        }
        let ua = uaparser(e.userAgent);
        e.browser = ua.browser.name;
        e.os = ua.os.name;
        e.device = ua.device.vendor ? ua.device.vendor + ua.device.model : '';
      }

      total.value = responseModel.data.total;
      tableData.value = list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  onMounted(ajaxQuery);

  // ---------------------- 详情 ----------------------
  const detailModal = ref<InstanceType<typeof OperationDetailModal>>();
  function showDetail(operateLogId: number) {
    detailModal.value?.show(operateLogId);
  }
</script>
