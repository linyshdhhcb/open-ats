<!--
  * 字典数据 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-drawer :width="1000" :open="visible" :body-style="{ paddingBottom: '80px' }" :title="$ui('字典值')" @close="onClose">
    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item :label="$ui('关键字')" class="ats-query-form-item">
          <a-input style="width: 300px" v-model:value="keywords" @change="search" :placeholder="$ui('关键字')" />
        </a-form-item>
        <a-form-item :label="$ui('禁用')" class="ats-query-form-item">
          <BooleanSelect v-model:value="disabledFlag" @change="search" style="width: 150px" />
        </a-form-item>

        <a-form-item class="ats-query-form-item ats-margin-left10">
          <a-button type="primary" @click="queryData">
            <template #icon> <SearchOutlined /> </template>
            {{ $ui('查询') }}
          </a-button>
          <a-button @click="resetQuery" class="ats-margin-left10">
            <template #icon> <ReloadOutlined /> </template>
            {{ $ui('重置') }}
          </a-button>
        </a-form-item>
      </a-row>
    </a-form>

    <a-row class="ats-table-btn-block">
      <div class="ats-table-operate-block">
        <a-button @click="addOrUpdateData()" type="primary" v-privilege="'support:dictData:add'">
          <template #icon>
            <PlusOutlined />
          </template>
          {{ $ui('新建') }}
        </a-button>

        <a-button
          @click="confirmBatchDelete"
          type="primary"
          danger
          :disabled="selectedRowKeyList.length === 0"
          v-privilege="'support:dictData:delete'"
        >
          <template #icon>
            <DeleteOutlined />
          </template>
          {{ $ui('批量删除') }}
        </a-button>
      </div>
      <div class="ats-table-setting-block"></div>
    </a-row>

    <a-table
      size="small"
      :dataSource="tableData"
      :columns="columns"
      rowKey="dictDataId"
      :pagination="false"
      :row-selection="{ selectedRowKeys: selectedRowKeyList, onChange: onSelectChange }"
      bordered
    >
      <template #bodyCell="{ record, column }">
        <template v-if="column.dataIndex === 'dataLabel'">
          <span v-if="record.color" :style="{ color: record.color }">{{ record.dataLabel }}</span>
          <span v-else> {{ record.dataLabel }} </span>
        </template>
        <template v-if="column.dataIndex === 'disabledFlag'">
          <a-switch
            v-if="canToggle"
            :checked="!record.disabledFlag"
            :disabled="updating"
            @change="(checked: boolean) => handleChangeDisabled(checked, record)"
            :checked-children="$ui('启用中')"
            :un-checked-children="$ui('已禁用')"
          />
          <span v-else>{{ record.disabledFlag ? $ui('已禁用') : $ui('启用中') }}</span>
        </template>
        <template v-if="column.dataIndex === 'action'">
          <a-button @click="addOrUpdateData(record)" type="link" v-privilege="'support:dictData:update'">{{ $ui('编辑') }}</a-button>
        </template>
      </template>
    </a-table>

    <div class="ats-query-table-page">{{ $ui('共计') }} {{ tableData.length }} {{ $ui('条') }}</div>
    <DictionaryDataFormModal ref="dictDataFormModalRef" @reloadList="queryData" />
  </a-drawer>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { DictItem } from '/@/types/system/dictionary-types';
  import { computed, reactive, ref, shallowRef } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import DictionaryDataFormModal from './dictionary-data-form-modal.vue';
  import { dictionaryApi } from '/@/api/system/dictionary-api';
  import { useLoading } from '/@/composables/use-loading';
  import { message, Modal, theme } from 'ant-design-vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import BooleanSelect from '/@/components/common/boolean-select.vue';
  import isNil from 'lodash/isNil.js';
  import { dictStyle } from '/@/constants/system/dictionary-constants';

  const pageLoading = useLoading();

  const { useToken } = theme;
  const { token } = useToken();

  // 是否展示抽屉
  const visible = ref(false);
  const dictId = ref<number>();
  const dictCode = ref('');

  function showModal(id: number, code: string) {
    selectedRowKeyList.value = [];
    dictDataList.value = [];
    tableData.value = [];
    dictId.value = id;
    dictCode.value = code;
    visible.value = true;
    queryData();
  }

  function onClose() {
    queryVersion++;
    visible.value = false;
    dictId.value = undefined;
    dictCode.value = '';
  }

  const columns = reactive([
    {
      get title() { return ui('值'); },
      dataIndex: 'dataValue',
    },
    {
      get title() { return ui('名称'); },
      dataIndex: 'dataLabel',
    },
    {
      get title() { return ui('状态'); },
      width: 90,
      dataIndex: 'disabledFlag',
    },
    {
      get title() { return ui('排序'); },
      width: 50,
      dataIndex: 'sortOrder',
    },
    {
      get title() { return ui('备注'); },
      width: 200,
      ellipsis: true,
      dataIndex: 'remark',
    },
    {
      get title() { return ui('更新时间'); },
      width: 150,
      dataIndex: 'updateTime',
    },
    {
      get title() { return ui('操作'); },
      width: 70,
      dataIndex: 'action',
    },
  ]);

  // ----------------------- 表格 查询 ------------------------
  const keywords = ref('');
  const disabledFlag = ref<boolean>();

  const selectedRowKeyList = ref<number[]>([]);
  const tableLoading = ref(false);
  type DictRow = DictItem & { color?: string };
  const canToggle = computed(() => hasWebPermission('support:dictData:updateDisabled'));
  const updating = shallowRef(false);
  const dictDataList = ref<DictRow[]>([]);
  const tableData = ref<DictRow[]>([]);

  function onSelectChange(selectedRowKeys: number[]) {
    selectedRowKeyList.value = selectedRowKeys;
  }

  function search() {
    tableData.value = dictDataList.value.filter((item) => {
      const searchTerm = keywords.value?.toLowerCase();
      const keywordsFilterFlag =
        !searchTerm || [item.dataValue, item.dataLabel, item.remark].some((value) => value?.toLowerCase().includes(searchTerm));
      let disabledFilterFlag = isNil(disabledFlag.value) ? true : item.disabledFlag === disabledFlag.value;
      return disabledFilterFlag && keywordsFilterFlag;
    });
  }

  function resetQuery() {
    keywords.value = '';
    disabledFlag.value = undefined;
    queryData();
  }

  let queryVersion = 0;
  async function queryData() {
    if (dictId.value == null) return;
    const version = ++queryVersion;
    try {
      tableLoading.value = true;
      const responseData = await dictionaryApi.getItems(dictId.value);
      if (version !== queryVersion) return;
      dictDataList.value = responseData.data.map((item) => {
        const style = dictStyle(item.dataStyle);
        return { ...item, color: style && token.value[style.color] };
      });
      search();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      if (version === queryVersion) tableLoading.value = false;
    }
  }

  // ----------------------- 启用/禁用 ------------------------
  async function handleChangeDisabled(enabled: boolean, dictData: DictRow) {
    if (updating.value || !canToggle.value) return;
    updating.value = true;
    pageLoading.show();
    try {
      await dictionaryApi.toggleItemDisabled(dictData.dictDataId);
      dictData.disabledFlag = !enabled;
      message.success(ui('操作成功'));
      if (dictData.dictId === dictId.value) await queryData();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      updating.value = false;
      pageLoading.hide();
    }
  }

  // ----------------------- 批量 删除 ------------------------

  function confirmBatchDelete() {
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要删除选中值吗?',
      okText: '删除',
      okType: 'danger',
      onOk() {
        batchDelete();
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  async function batchDelete() {
    try {
      pageLoading.show();
      await dictionaryApi.batchRemoveItems(selectedRowKeyList.value);
      message.success(ui('删除成功'));
      await queryData();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  // ----------------------- 弹窗表单操作 ------------------------

  const dictDataFormModalRef = ref<InstanceType<typeof DictionaryDataFormModal>>();
  function addOrUpdateData(rowData?: DictItem) {
    if (dictId.value == null) return;
    dictDataFormModalRef.value?.showModal(rowData, dictId.value, dictCode.value);
  }

  defineExpose({
    showModal,
  });
</script>
