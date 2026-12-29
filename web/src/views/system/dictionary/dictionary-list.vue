<!--
  * 数据 字典
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-form v-if="canQuery" class="ats-query-form">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('关键字')" class="ats-query-form-item">
        <a-input style="width: 300px" v-model:value="queryForm.keywords" :placeholder="$ui('编码/名称/备注')" />
      </a-form-item>
      <a-form-item :label="$ui('禁用')" class="ats-query-form-item">
        <BooleanSelect v-model:value="queryForm.disabledFlag" style="width: 150px" />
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

  <a-card size="small" :bordered="false" :hoverable="true">
    <a-row class="ats-table-btn-block">
      <div class="ats-table-operate-block">
        <a-button @click="addOrUpdateDict()" v-privilege="'support:dict:add'" type="primary">
          <template #icon>
            <PlusOutlined />
          </template>
          {{ $ui('新建') }}
        </a-button>

        <a-button @click="confirmBatchDelete" v-privilege="'support:dict:delete'" type="primary" danger :disabled="selectedRowKeyList.length === 0">
          <template #icon>
            <DeleteOutlined />
          </template>
          {{ $ui('批量删除') }}
        </a-button>
      </div>
      <div v-if="canQuery" class="ats-table-setting-block">
        <TableOperator class="ats-margin-bottom5" v-model="columns" :tableId="TABLE_ID_CONST.SUPPORT.DICT" :refresh="ajaxQuery" />
      </div>
    </a-row>

    <a-empty v-if="!canQuery" :description="$ui('没有字典查询权限')" />
    <a-table
      v-else
      size="small"
      :dataSource="tableData"
      :columns="columns"
      :loading="tableLoading"
      rowKey="dictId"
      :pagination="false"
      bordered
      :row-selection="{ selectedRowKeys: selectedRowKeyList, onChange: onSelectChange }"
    >
      <template #bodyCell="{ record, column }">
        <template v-if="column.dataIndex === 'dictCode'">
          <a v-if="canQueryItems" @click="showDictData(record)">{{ record.dictCode }}</a>
          <span v-else>{{ record.dictCode }}</span>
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
        <template v-else-if="column.dataIndex === 'action'">
          <div class="ats-table-operate">
            <a-button @click="addOrUpdateDict(record)" v-privilege="'support:dict:update'" type="link">{{ $ui('编辑') }}</a-button>
          </div>
        </template>
      </template>
    </a-table>

    <div v-if="canQuery" class="ats-query-table-page">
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

    <DictionaryFormModal ref="dictFormModalRef" @reloadList="ajaxQuery" />
    <!-- 值列表 -->
    <DictionaryDataModal ref="dictDataModalRef" />
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Dictionary } from '/@/types/system/dictionary-types';
  import DictionaryFormModal from './components/dictionary-form-modal.vue';
  import DictionaryDataModal from './components/dictionary-data-modal.vue';
  import { computed, onMounted, reactive, ref, shallowRef } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { message, Modal } from 'ant-design-vue';
  import { useLoading } from '/@/composables/use-loading';
  import { dictionaryApi } from '/@/api/system/dictionary-api';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';
  import BooleanSelect from '/@/components/common/boolean-select.vue';

  const pageLoading = useLoading();

  const columns = ref([
    {
      title: 'ID',
      width: 90,
      dataIndex: 'dictId',
    },
    {
      get title() { return ui('编码'); },
      dataIndex: 'dictCode',
    },
    {
      get title() { return ui('名称'); },
      dataIndex: 'dictName',
    },
    {
      get title() { return ui('备注'); },
      dataIndex: 'remark',
    },
    {
      get title() { return ui('状态'); },
      width: 90,
      dataIndex: 'disabledFlag',
    },
    {
      get title() { return ui('更新时间'); },
      width: 160,
      dataIndex: 'updateTime',
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      fixed: 'right',
      width: 50,
    },
  ]);

  // ---------------- 查询数据 -----------------

  const queryFormState: Parameters<typeof dictionaryApi.getPage>[0] = {
    keywords: '',
    disabledFlag: undefined,
    pageNum: 1,
    pageSize: 10,
  };
  const queryForm = reactive({ ...queryFormState });
  const tableLoading = ref(false);
  const selectedRowKeyList = ref<number[]>([]);
  const tableData = ref<Dictionary[]>([]);
  const canQuery = computed(() => hasWebPermission('support:dict:query'));
  const canQueryItems = computed(() => hasWebPermission('support:dictData:query'));
  const canToggle = computed(() => hasWebPermission('support:dict:updateDisabled'));
  const updating = shallowRef(false);
  const total = ref(0);
  const dictFormModalRef = ref<InstanceType<typeof DictionaryFormModal>>();
  const dictDataModalRef = ref<InstanceType<typeof DictionaryDataModal>>();

  // 显示操作记录弹窗
  function showDictData(dict: Dictionary) {
    dictDataModalRef.value?.showModal(dict.dictId, dict.dictCode);
  }

  function onSelectChange(selectedRowKeys: number[]) {
    selectedRowKeyList.value = selectedRowKeys;
  }

  function resetQuery() {
    Object.assign(queryForm, queryFormState);
    ajaxQuery();
  }
  function onSearch() {
    queryForm.pageNum = 1;
    return ajaxQuery();
  }
  async function ajaxQuery() {
    if (!canQuery.value) return;
    try {
      tableLoading.value = true;
      let responseData = await dictionaryApi.getPage(queryForm);
      total.value = responseData.data.total;
      tableData.value = responseData.data.list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  // ----------------------- 启用/禁用 ------------------------
  async function handleChangeDisabled(enabled: boolean, dict: Dictionary) {
    if (updating.value || !canToggle.value) return;
    updating.value = true;
    pageLoading.show();
    try {
      await dictionaryApi.toggleDisabled(dict.dictId);
      dict.disabledFlag = !enabled;
      message.success(ui('操作成功'));
      await onSearch();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      updating.value = false;
      pageLoading.hide();
    }
  }

  // ---------------- 批量 删除 -----------------

  function confirmBatchDelete() {
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要删除选中的字典吗?',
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
      await dictionaryApi.batchRemove(selectedRowKeyList.value);
      message.success(ui('删除成功'));
      await ajaxQuery();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  // ---------------- 添加/更新 -----------------

  function addOrUpdateDict(rowData?: Dictionary) {
    dictFormModalRef.value?.showModal(rowData);
  }

  onMounted(ajaxQuery);
</script>
