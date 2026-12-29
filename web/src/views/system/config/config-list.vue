<!--
  * 系统设置 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div>
    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item :label="$ui('参数Key')" class="ats-query-form-item">
          <a-input style="width: 300px" v-model:value="queryForm.configKey" :placeholder="$ui('请输入key')" />
        </a-form-item>

        <a-form-item class="ats-query-form-item ats-margin-left10">
          <a-button-group>
            <a-button type="primary" @click="onSearch" v-privilege="'support:config:query'">
              <template #icon>
                <SearchOutlined />
              </template>
              {{ $ui('查询') }}
            </a-button>
            <a-button @click="resetQuery" v-privilege="'support:config:query'">
              <template #icon>
                <ReloadOutlined />
              </template>
              {{ $ui('重置') }}
            </a-button>
          </a-button-group>
          <a-button @click="toEditOrAdd()" v-privilege="'support:config:add'" type="primary" class="ats-margin-left20">
            <template #icon>
              <PlusOutlined />
            </template>
            {{ $ui('新建') }}
          </a-button>
        </a-form-item>
      </a-row>
    </a-form>

    <a-card size="small" :bordered="false" :hoverable="true">
      <a-row justify="end">
        <TableOperator class="ats-margin-bottom5" v-model="columns" :tableId="TABLE_ID_CONST.SUPPORT.CONFIG" :refresh="ajaxQuery" />
      </a-row>

      <a-table size="small" :loading="tableLoading" bordered :dataSource="tableData" :columns="columns" rowKey="configId" :pagination="false">
        <template #bodyCell="{ record, column }">
          <template v-if="column.dataIndex === 'action'">
            <div class="ats-table-operate">
              <a-button @click="toEditOrAdd(record)" v-privilege="'support:config:update'" type="link">{{ $ui('编辑') }}</a-button>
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
    </a-card>
    <ConfigFormModal ref="configFormModal" @reloadList="resetQuery" />
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { ConfigItem } from '/@/types/system/config-types';
  import { onMounted, reactive, ref } from 'vue';
  import { configApi } from '/@/api/system/config-api';
  import ConfigFormModal from './components/config-form-modal.vue';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';

  const columns = ref([
    {
      title: 'id',
      width: 50,
      dataIndex: 'configId',
    },
    {
      get title() { return ui('参数key'); },
      dataIndex: 'configKey',
      ellipsis: true,
    },
    {
      get title() { return ui('参数名称'); },
      dataIndex: 'configName',
      ellipsis: true,
    },
    {
      get title() { return ui('参数值'); },
      dataIndex: 'configValue',
      ellipsis: true,
    },
    {
      get title() { return ui('备注'); },
      dataIndex: 'remark',
      ellipsis: true,
      width: 150,
    },
    {
      get title() { return ui('创建时间'); },
      dataIndex: 'createTime',
      width: 150,
    },
    {
      get title() { return ui('修改时间'); },
      dataIndex: 'updateTime',
      width: 150,
    },

    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      fixed: 'right',
      width: 60,
    },
  ]);

  // ---------------- 查询数据 -----------------------

  const queryFormState: Parameters<typeof configApi.getPage>[0] = {
    configKey: '',
    pageNum: 1,
    pageSize: 10,
  };
  const queryForm = reactive({ ...queryFormState });

  const tableLoading = ref(false);
  const tableData = ref<ConfigItem[]>([]);
  const total = ref(0);

  function resetQuery() {
    Object.assign(queryForm, queryFormState);
    ajaxQuery();
  }

  function onSearch() {
    queryForm.pageNum = 1;
    ajaxQuery();
  }

  async function ajaxQuery() {
    try {
      tableLoading.value = true;
      let responseModel = await configApi.getPage(queryForm);
      const list = responseModel.data.list;
      total.value = responseModel.data.total;
      tableData.value = list;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  // ------------------------- 表单操作 弹窗 ------------------------------

  const configFormModal = ref<InstanceType<typeof ConfigFormModal>>();
  function toEditOrAdd(rowData?: ConfigItem) {
    configFormModal.value?.showModal(rowData);
  }

  onMounted(ajaxQuery);
</script>
