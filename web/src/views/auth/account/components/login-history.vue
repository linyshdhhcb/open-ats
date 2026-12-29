<!--
  * 登录、登出 日志
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-form class="ats-query-form" ref="queryFormRef">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('时间')" class="ats-query-form-item">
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

  <a-table size="small" :dataSource="tableData" :columns="columns" bordered rowKey="loginLogId" :pagination="false" :loading="tableLoading">
    <template #bodyCell="{ text, record, column }">
      <template v-if="column.dataIndex === 'loginResult'">
        <template v-if="text === LOGIN_RESULT_ENUM.LOGIN_SUCCESS.value">
          <a-tag color="success">{{ $ui('登录成功') }}</a-tag>
        </template>
        <template v-if="text === LOGIN_RESULT_ENUM.LOGIN_FAIL.value">
          <a-tag color="error">{{ $ui('登录失败') }}</a-tag>
        </template>
        <template v-if="text === LOGIN_RESULT_ENUM.LOGIN_OUT.value">
          <a-tag color="processing">{{ $ui('退出登录') }}</a-tag>
        </template>
      </template>
      <template v-if="column.dataIndex === 'userAgent'">
        <div>{{ record.browser }} / {{ record.os }} / {{ record.device }}</div>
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
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { ClientInfo } from '/@/types/api-types';
  import type { LoginLog } from '/@/types/auth/login-log-types';
  import { onMounted, reactive, ref } from 'vue';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useTimeRanges } from '/@/composables/use-time-ranges';
  import uaparser from 'ua-parser-js';
  import { LOGIN_RESULT_ENUM } from '/@/constants/auth/login-log-enums';
  import { loginLogApi } from '/@/api/auth/login-log-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useTableHeight } from '/@/composables/use-table-height';

  const defaultTimeRanges = useTimeRanges();

  const columns = ref([
    {
      get title() { return ui('时间'); },
      dataIndex: 'createTime',
      width: 150,
    },
    {
      get title() { return ui('登录方式'); },
      dataIndex: 'remark',
      ellipsis: true,
      width: 90,
    },
    {
      get title() { return ui('登录设备'); },
      dataIndex: 'userAgent',
      ellipsis: true,
    },
    {
      get title() { return ui('IP地区'); },
      dataIndex: 'loginIpRegion',
      ellipsis: true,
    },
    {
      title: 'IP',
      dataIndex: 'loginIp',
      ellipsis: true,
      width: 120,
    },
    {
      get title() { return ui('结果'); },
      dataIndex: 'loginResult',
      ellipsis: true,
      width: 90,
    },
  ]);

  const queryFormState = {
    userName: '',
    ip: '',
    startDate: undefined,
    endDate: undefined,
    pageNum: 1,
    pageSize: 10,
  };
  const queryForm = reactive<Parameters<typeof loginLogApi.getMyPage>[0]>({ ...queryFormState });
  const createDateRange = ref([]);
  const defaultChooseTimeRange = defaultTimeRanges;
  // 时间变动
  function changeCreateDate(_dates: unknown, dateStrings: [string, string]) {
    queryForm.startDate = dateStrings[0];
    queryForm.endDate = dateStrings[1];
  }

  const tableLoading = ref(false);
  const tableData = ref<(LoginLog & ClientInfo)[]>([]);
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
      let responseModel = await loginLogApi.getMyPage(queryForm);

      const list: (LoginLog & ClientInfo)[] = responseModel.data.list;
      for (const e of list) {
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

  // ----------------- 表格自适应高度 --------------------
  const scrollY = ref(100);
  const queryFormRef = ref<FormInstance>();

  const autoCalcTableHeight = useTableHeight(scrollY, [queryFormRef], 10);

  onMounted(() => {
    ajaxQuery();
    autoCalcTableHeight();
  });

</script>
