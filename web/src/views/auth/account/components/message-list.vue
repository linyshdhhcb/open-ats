<template>
  <a-form class="ats-query-form">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('关键字')" class="ats-query-form-item">
        <a-input style="width: 300px" v-model:value.trim="queryForm.searchWord" :placeholder="$ui('标题/内容')" />
      </a-form-item>

      <a-form-item :label="$ui('类型')" class="ats-query-form-item">
        <enum-select style="width: 150px" v-model:value="queryForm.messageType" :placeholder="$ui('消息类型')" enum-name="MESSAGE_TYPE_ENUM" />
      </a-form-item>

      <a-form-item :label="$ui('消息时间')" class="ats-query-form-item">
        <a-space direction="vertical" :size="12">
          <a-range-picker v-model:value="searchDate" @change="dateChange" style="width: 220px" />
        </a-space>
      </a-form-item>

      <a-form-item :label="$ui('已读')" class="ats-query-form-item">
        <a-radio-group v-model:value="queryForm.readFlag" @change="quickQuery">
          <a-radio-button :value="null">{{ $ui('全部') }}</a-radio-button>
          <a-radio-button :value="false">{{ $ui('未读') }}</a-radio-button>
          <a-radio-button :value="true">{{ $ui('已读') }}</a-radio-button>
        </a-radio-group>
      </a-form-item>

      <a-form-item class="ats-query-form-item ats-margin-left10">
        <a-button-group>
          <a-button type="primary" @click="quickQuery">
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

  <a-table size="small" :loading="tableLoading" :dataSource="tableData" :columns="columns" rowKey="messageId" :pagination="false" bordered>
    <template #bodyCell="{ text, record, column }">
      <template v-if="column.dataIndex === 'messageType'">
        <span>{{ $enumPlugin.getDescByValue('MESSAGE_TYPE_ENUM', text) }}</span>
      </template>
      <template v-if="column.dataIndex === 'readFlag'">
        <span v-show="record.readFlag">{{ $ui('已读') }}</span>
        <span v-show="!record.readFlag" style="color: red">{{ $ui('未读') }}</span>
      </template>
      <template v-if="column.dataIndex === 'title'">
        <a @click="toDetail(record)" :class="{ read: record.readFlag }">
          【{{ $ui($enumPlugin.getDescByValue('MESSAGE_TYPE_ENUM', record.messageType)) }}】{{ record.workCompanyId ? $ui(text) : text }}
        </a>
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

  <MessageDetail ref="messageDetailRef" @refresh="ajaxQuery" />
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Dayjs } from 'dayjs';
  import type { MessageItem } from '/@/types/notification/message-types';
  import { reactive, ref, onMounted } from 'vue';
  import { messageApi } from '/@/api/notification/message-api';
  import { PAGE_SIZE, PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import MessageDetail from '/@/components/notification/message-detail.vue';
  import { useUserStore } from '/@/store/auth/user-store';

  const columns = reactive([
    {
      get title() { return ui('消息'); },
      dataIndex: 'title',
    },
    {
      get title() { return ui('已读'); },
      width: 80,
      dataIndex: 'readFlag',
    },
    {
      get title() { return ui('时间'); },
      dataIndex: 'createTime',
      width: 180,
    },
  ]);

  const queryFormState = {
    searchWord: '',
    messageType: undefined,
    readFlag: null,
    endDate: undefined,
    startDate: undefined,
    pageNum: 1,
    pageSize: PAGE_SIZE,
    searchCount: true,
  };
  const queryForm = reactive<Parameters<typeof messageApi.getMyPage>[0]>({ ...queryFormState });
  const tableLoading = ref(false);
  const tableData = ref<MessageItem[]>([]);
  const total = ref(0);

  // 日期选择
  let searchDate = ref<Dayjs[]>();

  function dateChange(_dates: unknown, dateStrings: [string, string]) {
    queryForm.startDate = dateStrings[0];
    queryForm.endDate = dateStrings[1];
  }

  function resetQuery() {
    searchDate.value = [];
    Object.assign(queryForm, queryFormState);
    ajaxQuery();
  }

  function quickQuery() {
    queryForm.pageNum = 1;
    ajaxQuery();
  }

  // 查询
  const user = useUserStore();
  let generation = 0;
  async function ajaxQuery() {
    const current = ++generation;
    const token = user.token;
    tableData.value = [];
    total.value = 0;
    try {
      tableLoading.value = true;
      const responseModel = await messageApi.getMyPage(queryForm);
      if (generation !== current || !user.isCurrentSession(token)) return;
      const list = responseModel.data.list;
      total.value = responseModel.data.total;
      tableData.value = list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      if (generation === current) tableLoading.value = false;
    }
  }

  // -------------------- 详情 -----------------------------------

  const messageDetailRef = ref<InstanceType<typeof MessageDetail>>();

  function toDetail(message: MessageItem) {
    messageDetailRef.value?.show(message);
  }

  onMounted(ajaxQuery);
</script>

<style scoped>
  .read { color: inherit; opacity: .7; }
</style>
