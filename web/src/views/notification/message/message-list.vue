<template>
  <!---------- 查询表单form begin ----------->
  <a-form class="ats-query-form">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('关键词')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.searchWord" :placeholder="$ui('关键词')" />
      </a-form-item>
      <a-form-item :label="$ui('类型')" class="ats-query-form-item">
        <enum-select style="width: 150px" v-model:value="queryForm.messageType" :placeholder="$ui('消息类型')" enum-name="MESSAGE_TYPE_ENUM" />
      </a-form-item>
      <a-form-item :label="$ui('是否已读')" class="ats-query-form-item">
        <EnumSelect width="120px" enum-name="FLAG_NUMBER_ENUM" v-model:value="queryForm.readFlag" />
      </a-form-item>
      <a-form-item :label="$ui('创建时间')" class="ats-query-form-item">
        <a-range-picker v-model:value="dateRange" :presets="defaultTimeRanges"  style="width: 200px" @change="onChangeCreateTime" />
      </a-form-item>
      <a-form-item class="ats-query-form-item">
        <a-button type="primary" v-privilege="'system:message:query'" @click="searchQuery">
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
      </a-form-item>
    </a-row>
  </a-form>
  <!---------- 查询表单form end ----------->

  <a-card size="small" :bordered="false" :hoverable="true">
    <!---------- 表格操作行 begin ----------->
    <a-row class="ats-table-btn-block">
      <div class="ats-table-operate-block">
        <a-button v-privilege="'system:message:send'" @click="showForm" type="primary">
          <template #icon>
            <PlusOutlined />
          </template>
          {{ $ui('发送消息') }}
        </a-button>
      </div>
      <div class="ats-table-setting-block">
        <TableOperator v-model="columns" :tableId="TABLE_ID_CONST.SUPPORT.MAIL" :refresh="queryData" />
      </div>
    </a-row>
    <!---------- 表格操作行 end ----------->

    <!---------- 表格 begin ----------->
    <a-table size="small" :dataSource="tableData" :columns="columns" rowKey="messageId" bordered :loading="tableLoading" :pagination="false">
      <template #bodyCell="{ record, column, text }">
        <template v-if="column.dataIndex === 'readFlag'">
          {{ text ? $ui('已读') : $ui('未读') }}
        </template>
        <template v-if="column.dataIndex === 'messageType'">
          {{ $enumPlugin.getDescByValue('MESSAGE_TYPE_ENUM', text) }}
        </template>
        <template v-if="column.dataIndex === 'action'">
          <div class="ats-table-operate">
            <a-button v-privilege="'system:message:delete'" @click="onDelete(record)" danger type="link">{{ $ui('删除') }}</a-button>
          </div>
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
        @change="queryData"
        :show-total="(total: number) => $t('list.total', { count: total })"
      />
    </div>

    <MessageSendForm ref="formRef" @reloadList="queryData" />
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Dayjs } from 'dayjs';
  import type { MessageItem } from '/@/types/notification/message-types';
  import { onMounted, reactive, ref } from 'vue';
  import { message, Modal } from 'ant-design-vue';
  import { useLoading } from '/@/composables/use-loading';
  import { messageApi } from '/@/api/notification/message-api';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import MessageSendForm from './components/message-send-form.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';
  import { useTimeRanges } from '/@/composables/use-time-ranges';

  const pageLoading = useLoading();
  const defaultTimeRanges = useTimeRanges();
  // ---------------------------- 表格列 ----------------------------

  const columns = ref([
    {
      get title() { return ui('消息类型'); },
      dataIndex: 'messageType',
      ellipsis: true,
      width: 100,
    },
    {
      get title() { return ui('消息标题'); },
      dataIndex: 'title',
      ellipsis: true,
    },
    {
      get title() { return ui('消息内容'); },
      dataIndex: 'content',
      ellipsis: true,
    },
    {
      get title() { return ui('接收人ID'); },
      dataIndex: 'receiverUserId',
      ellipsis: true,
      width: 100,
    },
    {
      get title() { return ui('已读'); },
      dataIndex: 'readFlag',
      width: 50,
    },
    {
      get title() { return ui('已读时间'); },
      dataIndex: 'readTime',
      width: 150,
    },
    {
      get title() { return ui('创建时间'); },
      dataIndex: 'createTime',
      width: 150,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      fixed: 'right',
      width: 60,
    },
  ]);

  // ---------------------------- 查询数据表单和方法 ----------------------------

  const queryFormState = {
    searchWord: undefined, //关键词
    pageNum: 1,
    pageSize: 10,
    readFlag: undefined,
    startDate: undefined,
    endDate: undefined,
    messageType: undefined,
  };
  function onChangeCreateTime(_dates: unknown, dateStrings: [string, string]) {
    queryForm.startDate = dateStrings[0];
    queryForm.endDate = dateStrings[1];
  }
  // 查询表单form
  const dateRange = ref<[Dayjs, Dayjs] | null>(null);
  const queryForm = reactive<Parameters<typeof messageApi.getPage>[0]>({ ...queryFormState });
  // 表格加载loading
  const tableLoading = ref(false);
  // 表格数据
  const tableData = ref<MessageItem[]>([]);
  // 总数
  const total = ref(0);

  // 重置查询条件
  function resetQuery() {
    let pageSize = queryForm.pageSize;
    dateRange.value = null;
    Object.assign(queryForm, queryFormState);
    queryForm.pageSize = pageSize;
    queryData();
  }

  function searchQuery() {
    queryForm.pageNum = 1;
    queryData();
  }

  // 查询数据
  async function queryData() {
    tableLoading.value = true;
    try {
      let queryResult = await messageApi.getPage(queryForm);
      tableData.value = queryResult.data.list;
      total.value = queryResult.data.total;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  onMounted(queryData);

  // ---------------------------- 添加/修改 ----------------------------
  const formRef = ref<InstanceType<typeof MessageSendForm>>();

  function showForm() {
    formRef.value?.show();
  }

  //确认删除
  function onDelete(data: MessageItem) {
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要删除选吗?',
      okText: '删除',
      okType: 'danger',
      onOk() {
        requestDelete(data);
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  async function requestDelete(data: MessageItem) {
    try {
      pageLoading.show();
      await messageApi.remove(data.messageId);
      message.success(ui('删除成功'));
      queryData();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }
</script>
